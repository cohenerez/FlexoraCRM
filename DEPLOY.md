# Deploying Flexora CRM

One server, one domain, three containers behind nginx. Written for Oracle
Cloud, but nothing here is Oracle-specific apart from the firewall section.

Development still runs the way it always has — `docker-compose.yml` for the
database and `mvn -pl backend spring-boot:run` — and none of that changes.

---

## 1. The server

Any Ubuntu 22.04 or 24.04 machine with 2 GB of RAM or more. On Oracle Cloud
Free an Ampere A1 with 2 OCPU / 12 GB is far more than enough.

```bash
sudo apt update && sudo apt install -y docker.io docker-compose-v2 git
sudo usermod -aG docker "$USER"   # log out and back in for this to apply
```

### The firewall, which catches everyone on Oracle

Oracle instances are closed twice over, and opening one is not enough.

**In the console:** Networking → Virtual Cloud Networks → your VCN → Subnet →
Security List → add ingress rules for TCP 80 and 443 from `0.0.0.0/0`.

**On the machine**, the Ubuntu image also ships iptables rules that drop
everything but SSH:

```bash
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
sudo netfilter-persistent save
```

If the site is unreachable and the containers are healthy, it is almost
always one of these two.

---

## 2. The domain

Point an A record at the server's public IP and wait for it to resolve:

```bash
dig +short crm.example.co.il
```

Do not continue until that prints the server's address. Let's Encrypt
validates over HTTP, so a certificate cannot be issued before DNS is live.

---

## 3. The code and its settings

```bash
git clone <repo> /opt/flexora && cd /opt/flexora
cp .env.prod.example .env.prod
openssl rand -base64 32    # for APP_TOKEN_KEY
```

Fill in `.env.prod`. `DOMAIN`, `PUBLIC_URL`, the database password, the two
account passwords and `APP_TOKEN_KEY` are required; Google and SMS can be
left empty and switched on later.

`APP_TOKEN_KEY` is generated once and then left alone. Changing it makes every
stored Google token unreadable and everyone connected has to reconnect.

---

## 4. The certificate, before the first start

nginx will not start without a certificate, and the certificate cannot be
issued without something answering on port 80. So the first one is obtained
on its own, once:

```bash
set -a && source .env.prod && set +a

docker run --rm -p 80:80 \
  -v flexora_certbot-conf:/etc/letsencrypt \
  -v flexora_certbot-www:/var/www/certbot \
  certbot/certbot certonly --standalone \
  -d "$DOMAIN" --agree-tos -m you@example.com --no-eff-email
```

The volume names are prefixed with the compose project name, which is the
directory name — `/opt/flexora` gives `flexora_certbot-conf`. Check with
`docker volume ls` if the first run cannot find them.

Renewals after this are automatic: the `certbot` service wakes every twelve
hours and renews anything within thirty days of expiry.

---

## 5. Start

```bash
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
docker compose -f docker-compose.prod.yml ps
docker compose -f docker-compose.prod.yml logs -f backend
```

The first build takes several minutes: Maven and npm both download the world.

Then open `https://crm.example.co.il` and sign in.

### What is reachable from outside

Only ports 80 and 443, and 80 only redirects. Postgres and the backend have
no published ports at all — they talk over the internal network by name.
This is the main difference from `docker-compose.yml`, which publishes 5432
so you can reach it from your laptop. On a public server that would put the
database on the open internet.

---

## 6. Google, once the domain exists

In Google Cloud Console → Clients, create a second OAuth client for
production (keep `flexora-crm-local` for your machine) with the redirect URI:

```
https://crm.example.co.il/api/google/callback
```

Put its id and secret in `.env.prod` and restart the backend. Compose builds
`GOOGLE_REDIRECT_URI` and `GOOGLE_RETURN_URI` from `PUBLIC_URL`, so there is
nothing else to set.

A real domain also makes verification possible, which is what ends the
seven-day refresh-token expiry of Testing mode. Until then, a connection has
to be renewed weekly — and anything scheduled stops silently when it lapses.

---

## 7. Backups

```bash
sudo crontab -e
# 0 3 * * * /opt/flexora/scripts/backup-db.sh >> /var/log/flexora-backup.log 2>&1
```

Dumps land in `/opt/flexora/backups`, compressed, checked, and pruned after
thirty days.

**A dump on the same disk as the database is not a backup.** It survives a bad
migration; it does not survive the server. Set up a copy off the machine —
the last line of `scripts/backup-db.sh` shows where that goes.

Test a restore before anyone depends on it:

```bash
gunzip -c backups/flexora-<stamp>.sql.gz | \
  docker exec -i flexora-db psql -U "$DB_USER" -d restore_test
```

---

## 8. Updating

```bash
cd /opt/flexora && git pull
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

Take a backup first. The schema is still managed by Hibernate (see below),
which means an update can change tables on its own.

---

## Still open

**Flyway.** The schema is created by `spring.jpa.hibernate.ddl-auto=update`.
That is fine while the only data is ours and wrong once it is Efrat's: it
applies whatever the entities imply, with no record of what changed and no way
back. Before real data goes in, the schema needs a baseline migration and
`ddl-auto=validate`.

To generate the baseline from the current entities:

```bash
mvn -pl backend spring-boot:run \
  -Dspring-boot.run.arguments="\
--spring.jpa.properties.jakarta.persistence.schema-generation.scripts.action=create \
--spring.jpa.properties.jakarta.persistence.schema-generation.scripts.create-target=V1__baseline.sql"
```

Then move `V1__baseline.sql` into `backend/src/main/resources/db/migration/`,
add the Flyway dependency, and switch `ddl-auto` to `validate`.

**Leftover tables.** The database still holds tables from the code that was
removed — `contracts`, `leads`, `tickets`, `oauth_users`, `email_templates`
and others. `ddl-auto=update` creates but never drops. The Flyway baseline is
the moment to leave them behind.
