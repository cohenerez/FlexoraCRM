// src/pages/ParticipantDetailPage.js
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Divider,
  Grid,
  Paper,
  Stack,
  Typography,
} from '@mui/material';
import { DataGrid } from '@mui/x-data-grid';
import { useNavigate, useParams } from 'react-router-dom';

import { pairingsApi, participantsApi, tasksApi } from '../api/resources';
import useIsPhone from '../hooks/useIsPhone';
import PairingFormDialog from '../components/PairingFormDialog';
import Person from '../components/Person';
import RefreshBar from '../components/RefreshBar';
import useLoader from '../hooks/useLoader';
import TaskFormDialog from '../components/TaskFormDialog';
import TaskList from '../components/TaskList';
import WhatsAppButton from '../components/WhatsAppButton';
import { messages } from '../whatsapp';
import ParticipantFormDialog from '../components/ParticipantFormDialog';
import {
  GENDER,
  INVITATION_CHANNEL,
  INVITATION_STATUS,
  PAIRING_ORIGIN,
  PAIRING_STATUS,
  PAIRING_STATUS_COLOR,
  PARTICIPANT_SOURCE,
  PARTICIPANT_STATUS,
  PARTICIPANT_STATUS_COLOR,
  formatDate,
  formatDateTime,
  formatRange,
  label,
} from '../labels';

function Field({ title, children }) {
  return (
    <Grid size={{ xs: 6, sm: 4, md: 3 }}>
      <Typography variant="caption" color="text.secondary" display="block">{title}</Typography>
      <Typography variant="body2">{children || '—'}</Typography>
    </Grid>
  );
}

// What a phone keeps. The person and what state they are in survive;
// everything else is a column you can see on a laptop.
const PHONE_COLUMNS = { channel: false, respondedAt: false };

export default function ParticipantDetailPage() {
  const isPhone = useIsPhone();
  const { id } = useParams();
  const navigate = useNavigate();

  const [participant, setParticipant] = useState(null);
  const [invitations, setInvitations] = useState([]);
  const [met, setMet] = useState([]);
  const [error, setError] = useState(null);
  const [pairings, setPairings] = useState([]);
  const [editOpen, setEditOpen] = useState(false);
  const [pairingOpen, setPairingOpen] = useState(false);
  const { loading, refreshing, run } = useLoader();
  const [tasks, setTasks] = useState([]);
  const [taskOpen, setTaskOpen] = useState(false);

  // Settled rather than all: a failing history should not hide the person's
  // details, and the message should name the part that actually broke.
  // Ticking a box should look instant. The row flips here and the server is
  // told after; only a failure puts it back, and nothing reloads the page.
  const toggleTask = useCallback((task) => {
    const next = task.status === 'DONE' ? 'OPEN' : 'DONE';
    setTasks((prev) => prev.map((item) => (item.id === task.id
      ? { ...item, status: next }
      : item)));
    tasksApi.toggle(task.id).catch(() => {
      setTasks((prev) => prev.map((item) => (item.id === task.id
        ? { ...item, status: task.status }
        : item)));
      setError('עדכון המשימה נכשל');
    });
  }, []);

  const load = useCallback(() => run(async () => {
    setError(null);
    const [person, history, metPeople, matches, todo] = await Promise.allSettled([
      participantsApi.get(id),
      participantsApi.invitations(id),
      participantsApi.met(id),
      pairingsApi.byParticipant(id),
      tasksApi.byParticipant(id),
    ]);

    if (person.status === 'fulfilled') setParticipant(person.value);
    setInvitations(history.status === 'fulfilled' ? history.value : []);
    setMet(metPeople.status === 'fulfilled' ? metPeople.value : []);
    setPairings(matches.status === 'fulfilled' ? matches.value : []);
    setTasks(todo.status === 'fulfilled' ? todo.value : []);

    const failures = [
      person.status === 'rejected' && 'פרטי המשתתף',
      history.status === 'rejected' && 'היסטוריית המפגשים',
      metPeople.status === 'rejected' && 'רשימת מי שכבר נפגש',
      matches.status === 'rejected' && 'השידוכים',
      todo.status === 'rejected' && 'המשימות',
    ].filter(Boolean);

    if (failures.length) {
      setError(`טעינה נכשלה: ${failures.join(', ')}`);
    }
  }), [run, id]);

  useEffect(() => { load(); }, [load]);

  const stats = useMemo(() => ({
    invited: invitations.length,
    attended: invitations.filter((i) => i.status === 'ATTENDED').length,
    noShow: invitations.filter((i) => i.status === 'NO_SHOW').length,
  }), [invitations]);

  const columns = useMemo(() => [
    { field: 'eventTitle', headerName: 'מפגש', flex: 1, minWidth: 180 },
    {
      field: 'eventStartsAt',
      headerName: 'מועד',
      width: isPhone ? 118 : 150,
      valueFormatter: (value) => formatDateTime(value),
    },
    {
      field: 'status',
      headerName: 'סטטוס',
      width: 130,
      valueFormatter: (value) => label(INVITATION_STATUS, value),
    },
    {
      field: 'channel',
      headerName: 'ערוץ',
      width: 110,
      valueFormatter: (value) => label(INVITATION_CHANNEL, value),
    },
    {
      field: 'respondedAt',
      headerName: 'תאריך תגובה',
      width: 150,
      valueFormatter: (value) => formatDateTime(value),
    },
  ], [isPhone]);

  // Only while there is genuinely nothing to show. A reload over existing
  // content leaves the content alone - see useLoader.
  if (loading) {
    return <Box sx={{ p: 6, textAlign: 'center' }}><CircularProgress /></Box>;
  }

  if (!participant) {
    return (
      <Box>
        <Alert severity="error">{error || 'המשתתף לא נמצא'}</Alert>
        <Button sx={{ mt: 2 }} onClick={() => navigate('/participants')}>חזרה למשתתפים</Button>
      </Box>
    );
  }

  const preferences = participant.preferences || {};
  const range = formatRange(preferences.ageMin, preferences.ageMax);

  return (
    <Box>
      <RefreshBar active={refreshing} />

      <Button size="small" onClick={() => navigate('/participants')} sx={{ mb: 2, mr: -1.5 }}>
        חזרה למשתתפים
      </Button>

      {error && <Alert severity="warning" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Paper variant="outlined" sx={{ p: 3.5, mb: 3 }}>
        <Stack direction="row" spacing={2} alignItems="center" flexWrap="wrap" useFlexGap>
          <Person name={participant.fullName} size={52} detail={[participant.city, range && `מחפש/ת ${range}`].filter(Boolean).join(' · ')} />
          <Chip
            size="small"
            label={label(PARTICIPANT_STATUS, participant.status)}
            color={PARTICIPANT_STATUS_COLOR[participant.status] || 'default'}
            variant="outlined"
          />
          <Box sx={{ flexGrow: 1 }} />
          <WhatsAppButton phone={participant.phone} text={messages.followUp(participant.fullName)} />
          <Button size="small" variant="outlined" onClick={() => setEditOpen(true)}>עריכה</Button>
        </Stack>

        <Grid container spacing={2} sx={{ mt: 1 }}>
          <Field title="טלפון">{participant.phone}</Field>
          <Field title="מייל">{participant.email}</Field>
          <Field title="גיל">{participant.age}</Field>
          <Field title="תאריך לידה">{formatDate(participant.birthDate)}</Field>
          <Field title="מגדר">{label(GENDER, participant.gender)}</Field>
          <Field title="עיר">{participant.city}</Field>
          <Field title="מקור">{label(PARTICIPANT_SOURCE, participant.source)}</Field>
          <Field title="אישור הודעות">{participant.marketingConsent ? 'כן' : 'לא'}</Field>
        </Grid>

        <Divider sx={{ my: 2 }} />
        <Typography variant="subtitle2" color="text.secondary" gutterBottom>מה מחפש/ת</Typography>
        <Grid container spacing={2}>
          <Field title="מגדר מועדף">{label(GENDER, preferences.preferredGender)}</Field>
          <Field title="טווח גילאים">{range}</Field>
          <Field title="אזורים">{preferences.areas}</Field>
        </Grid>

        {participant.notes && (
          <>
            <Divider sx={{ my: 2 }} />
            <Typography variant="caption" color="text.secondary" display="block">הערות</Typography>
            <Typography variant="body2">{participant.notes}</Typography>
          </>
        )}
      </Paper>

      <Stack direction="row" spacing={3} sx={{ mb: 2 }} flexWrap="wrap" useFlexGap>
        <Typography variant="body2">הוזמן ל־<strong>{stats.invited}</strong> מפגשים</Typography>
        <Typography variant="body2">הגיע ל־<strong>{stats.attended}</strong></Typography>
        <Typography variant="body2">לא הגיע ל־<strong>{stats.noShow}</strong></Typography>
      </Stack>

      {met.length > 0 && (
        <Alert severity="info" sx={{ mb: 2 }}>
          כבר נפגש/ה עם: {met.map((person) => person.fullName).join(', ')}
        </Alert>
      )}

      <Stack direction="row" alignItems="center" sx={{ mb: 1 }} spacing={2}>
        <Typography variant="h6">משימות</Typography>
        <Box sx={{ flexGrow: 1 }} />
        <Button size="small" variant="outlined" onClick={() => setTaskOpen(true)}>
          משימה חדשה
        </Button>
      </Stack>

      <Paper variant="outlined" sx={{ mb: 3, overflow: 'hidden' }}>
        <TaskList
          tasks={tasks}
          onToggle={toggleTask}
          emptyText="אין משימות למשתתף הזה."
        />
      </Paper>

      <Stack direction="row" alignItems="center" sx={{ mb: 1 }} spacing={2}>
        <Typography variant="h6">שידוכים</Typography>
        <Box sx={{ flexGrow: 1 }} />
        <Button size="small" variant="outlined" onClick={() => setPairingOpen(true)}>
          שידוך חדש
        </Button>
      </Stack>

      <Paper variant="outlined" sx={{ p: 2.5, mb: 3 }}>
        {pairings.length === 0 ? (
          <Typography variant="body2" color="text.secondary">אין שידוכים רשומים.</Typography>
        ) : (
          <Stack spacing={1}>
            {pairings.map((pairing) => {
              const otherName = pairing.participantAId === Number(id)
                ? pairing.participantBName
                : pairing.participantAName;
              return (
                <Stack key={pairing.id} direction="row" alignItems="center" spacing={1}>
                  <Chip
                    size="small"
                    label={label(PAIRING_STATUS, pairing.status)}
                    color={PAIRING_STATUS_COLOR[pairing.status] || 'default'}
                    variant="outlined"
                  />
                  <Typography variant="body2">{otherName}</Typography>
                  <Typography variant="body2" color="text.secondary">
                    {label(PAIRING_ORIGIN, pairing.origin)}
                    {pairing.sourceEventTitle ? ` · ${pairing.sourceEventTitle}` : ''}
                  </Typography>
                </Stack>
              );
            })}
          </Stack>
        )}
      </Paper>

      <Typography variant="h6" gutterBottom>היסטוריית מפגשים</Typography>
      <Paper variant="outlined" sx={{ height: 420, overflow: 'hidden' }}>
        <DataGrid
          columnVisibilityModel={isPhone ? PHONE_COLUMNS : undefined}
          disableColumnMenu={isPhone}
          disableColumnSorting={isPhone}
          rows={invitations}
          columns={columns}
          disableRowSelectionOnClick
          onRowClick={(params) => navigate(`/events/${params.row.eventId}`)}
          sx={{ '& .MuiDataGrid-row': { cursor: 'pointer' } }}
          initialState={{ pagination: { paginationModel: { pageSize: 25 } } }}
          pageSizeOptions={[25, 50]}
        />
      </Paper>

      <TaskFormDialog
        open={taskOpen}
        onClose={() => setTaskOpen(false)}
        fixedParticipant={participant}
        onSaved={load}
      />

      <PairingFormDialog
        open={pairingOpen}
        onClose={() => setPairingOpen(false)}
        fixedParticipant={participant}
        onSaved={load}
      />

      <ParticipantFormDialog
        open={editOpen}
        onClose={() => setEditOpen(false)}
        participant={participant}
        onSaved={load}
      />
    </Box>
  );
}
