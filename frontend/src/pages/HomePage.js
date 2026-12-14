// src/pages/HomePage.js
import React, { useCallback, useEffect, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  Divider,
  Paper,
  Stack,
  Typography,
} from '@mui/material';
import { Link } from 'react-router-dom';

import { eventsApi, pairingsApi, participantsApi, tasksApi } from '../api/resources';
import PageHeader from '../components/PageHeader';
import Person from '../components/Person';
import RefreshBar from '../components/RefreshBar';
import TaskList from '../components/TaskList';
import useLoader from '../hooks/useLoader';
import { formatDateTime, label, plural, PAIRING_STATUS } from '../labels';
import { tokens } from '../theme';

function greeting(hour) {
  if (hour < 5) return 'לילה טוב';
  if (hour < 12) return 'בוקר טוב';
  if (hour < 17) return 'צהריים טובים';
  if (hour < 21) return 'ערב טוב';
  return 'לילה טוב';
}

const today = () => new Date().toISOString().slice(0, 10);

/** A quiet number with its name, for the strip under the greeting. */
function Figure({ value, caption, to }) {
  const body = (
    <Box sx={{ minWidth: 92 }}>
      <Typography sx={{ fontSize: '1.75rem', fontWeight: 600, lineHeight: 1.1 }}>
        {value}
      </Typography>
      <Typography variant="caption">{caption}</Typography>
    </Box>
  );
  return to ? (
    <Box component={Link} to={to} sx={{ textDecoration: 'none', color: 'inherit' }}>
      {body}
    </Box>
  ) : body;
}

function Section({ title, action, actionTo, children }) {
  return (
    <Paper variant="outlined" sx={{ p: 2.5 }}>
      <Stack direction="row" alignItems="center" sx={{ mb: 1.5 }}>
        <Typography variant="h6">{title}</Typography>
        <Box sx={{ flexGrow: 1 }} />
        {action && (
          <Button size="small" component={Link} to={actionTo}>{action}</Button>
        )}
      </Stack>
      {children}
    </Paper>
  );
}

/**
 * What needs Efrat today.
 *
 * Deliberately not a wall of statistics. A matchmaker opening this in the
 * morning is asking what is waiting for her, so the screen is made of things
 * she can act on - a task she can tick here, a match that has been sitting
 * unsent, the next evening and who has answered. The few plain numbers sit in
 * one strip underneath, where they inform without taking the stage.
 */
export default function HomePage() {
  const [tasks, setTasks] = useState([]);
  const [events, setEvents] = useState([]);
  const [waiting, setWaiting] = useState([]);
  const [participants, setParticipants] = useState([]);
  const [error, setError] = useState(null);
  const { loading, refreshing, run } = useLoader();

  const load = useCallback(() => run(async () => {
    const [openTasks, allEvents, suggested, people] = await Promise.allSettled([
      tasksApi.list({ status: 'OPEN' }),
      eventsApi.list(),
      pairingsApi.list({ status: 'SUGGESTED' }),
      participantsApi.search({ status: 'ACTIVE' }),
    ]);

    setTasks(openTasks.status === 'fulfilled' ? openTasks.value : []);
    setEvents(allEvents.status === 'fulfilled' ? allEvents.value : []);
    setWaiting(suggested.status === 'fulfilled' ? suggested.value : []);
    setParticipants(people.status === 'fulfilled' ? people.value : []);

    const failed = [
      openTasks.status === 'rejected' && 'המשימות',
      allEvents.status === 'rejected' && 'המפגשים',
      suggested.status === 'rejected' && 'השידוכים',
      people.status === 'rejected' && 'המשתתפים',
    ].filter(Boolean);
    setError(failed.length ? `טעינה נכשלה: ${failed.join(', ')}` : null);
  }), [run]);

  useEffect(() => { load(); }, [load]);

  const toggleTask = (task) => {
    setTasks((prev) => prev.filter((item) => item.id !== task.id));
    tasksApi.toggle(task.id).catch(() => { setError('עדכון המשימה נכשל'); load(); });
  };

  // Due today or overdue. Anything dated later is not today's problem, and a
  // task with no date waits until she goes looking for it.
  const stamp = today();
  const forToday = tasks.filter((task) => task.dueOn && task.dueOn <= stamp);
  const overdue = forToday.filter((task) => task.overdue);

  const upcoming = events
    .filter((event) => event.startsAt && event.startsAt >= new Date().toISOString())
    .sort((a, b) => a.startsAt.localeCompare(b.startsAt));
  const next = upcoming[0];

  const hour = new Date().getHours();

  return (
    <Box>
      <PageHeader
        title={greeting(hour)}
        subtitle={new Date().toLocaleDateString('he-IL', {
          weekday: 'long', day: 'numeric', month: 'long',
        })}
      />

      <RefreshBar active={loading || refreshing} />

      {error && <Alert severity="warning" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Paper variant="outlined" sx={{ p: 2.5, mb: 3 }}>
        <Stack
          direction="row"
          spacing={4}
          divider={<Divider orientation="vertical" flexItem />}
          flexWrap="wrap"
          useFlexGap
          sx={{ justifyContent: 'space-between' }}
        >
          <Figure value={participants.length} caption="משתתפים פעילים" to="/participants" />
          <Figure value={upcoming.length} caption="מפגשים קרובים" to="/events" />
          <Figure value={waiting.length} caption="שידוכים ממתינים" to="/pairings" />
          <Figure value={tasks.length} caption="משימות פתוחות" to="/tasks" />
        </Stack>
      </Paper>

      <Stack direction={{ xs: 'column', md: 'row' }} spacing={3} alignItems="flex-start">
        <Box sx={{ flex: 2, minWidth: 0 }}>
          <Section title="להיום" action="כל המשימות" actionTo="/tasks">
            {overdue.length > 0 && (
              <Alert severity="warning" sx={{ mb: 1.5 }}>
                {plural(overdue.length, 'משימה אחת באיחור', 'משימות באיחור')}
              </Alert>
            )}
            <TaskList
              tasks={forToday}
              onToggle={toggleTask}
              emptyText={loading ? ' ' : 'אין משימות להיום. יום נקי.'}
            />
          </Section>
        </Box>

        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Stack spacing={3}>
            <Section title="המפגש הקרוב" action={next ? 'לפרטים' : null} actionTo={next ? `/events/${next.id}` : null}>
              {next ? (
                <Box>
                  <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>{next.title}</Typography>
                  <Typography variant="body2" color="text.secondary">
                    {formatDateTime(next.startsAt)}
                    {next.location ? ` · ${next.location}` : ''}
                  </Typography>
                  <Stack direction="row" spacing={1} sx={{ mt: 1.5 }} flexWrap="wrap" useFlexGap>
                    <Chip size="small" variant="outlined" label={`אישרו ${next.confirmedCount ?? 0}`} />
                    {next.capacity != null && (
                      <Chip size="small" variant="outlined" label={`קיבולת ${next.capacity}`} />
                    )}
                  </Stack>
                </Box>
              ) : (
                <Typography variant="body2" color="text.secondary">
                  אין מפגש קרוב ביומן.
                </Typography>
              )}
            </Section>

            <Section title="ממתינים להעברת פרטים" action="כל השידוכים" actionTo="/pairings">
              {waiting.length === 0 ? (
                <Typography variant="body2" color="text.secondary">
                  {loading ? ' ' : 'אין שידוכים שממתינים.'}
                </Typography>
              ) : (
                <Stack
                  divider={<Box sx={{ borderBottom: `1px solid ${tokens.line}` }} />}
                >
                  {waiting.slice(0, 5).map((pairing) => (
                    <Box
                      key={pairing.id}
                      component={Link}
                      to="/pairings"
                      sx={{ textDecoration: 'none', color: 'inherit', py: 1 }}
                    >
                      <Person
                        name={pairing.participantAName}
                        detail={`עם ${pairing.participantBName} · ${label(PAIRING_STATUS, pairing.status)}`}
                        size={32}
                      />
                    </Box>
                  ))}
                </Stack>
              )}
            </Section>
          </Stack>
        </Box>
      </Stack>
    </Box>
  );
}
