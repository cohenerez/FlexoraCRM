FROM node:22.16.0-alpine 
WORKDIR /app

COPY . .

RUN npm ci 
RUN npm run build

ENV NODE_ENV production

CMD [ "npx", "serve", "-s", "build" ]