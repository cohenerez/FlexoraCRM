// src/pages/EventDetailPage.js
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  AlertTitle,
  Box,
  Button,
  Chip,
  CircularProgress,
  MenuItem,
  Paper,
  Select,
  Stack,
  Typography,
} from '@mui/material';
import DeleteIcon from '@mui/icons-material/Delete';
import { DataGrid, GridActionsCellItem } from '@mui/x-data-grid';
import { useNavigate, useParams } from 'react-router-dom';

import { eventsApi, invitationsApi } from '../api/resources';
import { useAuth } from '../auth/AuthContext';
import { isAdmin } from '../auth/roles';
import {
  EVENT_STATUS,
  EVENT_STATUS_COLOR,
  GENDER,
  INVITATION_CHANNEL,
  INVITATION_STATUS,
  formatDateTime,
  label,
} from '../labels';
import EventFormDialog from '../components/EventFormDialog';
import InviteDialog from '../components/InviteDialog';

// How the two know each other, for the warning line. A pair can be both
// matched and seen at the same evenings, and then both are worth saying.
function metPairDetail(pair) {
  const parts = [];
  if (pair.viaPairing) parts.push('שודכו');
  if (pair.sharedEvents > 1) parts.push(`${pair.sharedEvents} מפגשים משותפים`);
  else if (pair.sharedEvents === 1) parts.push('מפגש משותף');
  return parts.length ? ` — ${parts.join(', ')}` : '';
}

export default function EventDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const canDelete = isAdmin(user);

  const [event, setEvent] = useState(null);
  const [invitations, setInvitations] = useState([]);
  const [metPairs, setMetPairs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [inviteOpen, setInviteOpen] = useState(false);
  const [editOpen, setEditOpen] = useState(false);

  const load = useCallback(async () => {
    setError(null);
    const [eventData, invitationData, pairData] = await Promise.allSettled([
      eventsApi.get(id),
      eventsApi.invitations(id),
      eventsApi.metPairs(id),
    ]);

    if (eventData.status === 'fulfilled') setEvent(eventData.value);
    setInvitations(invitationData.status === 'fulfilled' ? invitationData.value : []);
    setMetPairs(pairData.status === 'fulfilled' ? pairData.value : []);

    const failures = [
      eventData.status === 'rejected' && 'פרטי המפגש',
      invitationData.status === 'rejected' && 'רשימת המוזמנים',
      pairData.status === 'rejected' && 'התראת הזוגות',
    ].filter(Boolean);

    if (failures.length) {
      setError(`טעינה נכשלה: ${failures.join(', ')}`);
    }
    setLoading(false);
  }, [id]);

  useEffect(() => { load(); }, [load]);

  const changeStatus = useCallback(async (invitationId, status) => {
    try {
      await invitationsApi.setStatus(invitationId, status);
      await load();
    } catch (err) {
      setError(err.status === 409
        ? 'המפגש מלא. העבירי מישהו לרשימת המתנה לפני אישור נוסף.'
        : 'עדכון הסטטוס נכשל');
    }
  }, [load]);

  const removeInvitation = useCallback(async (invitationId) => {
    try {
      await invitationsApi.remove(invitationId);
      await load();
    } catch (err) {
      setError('הסרת המוזמן נכשלה');
    }
  }, [load]);

  const columns = useMemo(() => [
    { field: 'participantName', headerName: 'שם', flex: 1, minWidth: 140 },
    { field: 'participantPhone', headerName: 'טלפון', width: 130 },
    { field: 'participantAge', headerName: 'גיל', width: 70, type: 'number' },
    {
      field: 'participantGender',
      headerName: 'מגדר',
      width: 90,
      valueFormatter: (value) => label(GENDER, value),
    },
    { field: 'participantCity', headerName: 'עיר', width: 110 },
    {
      field: 'status',
      headerName: 'סטטוס',
      width: 160,
      sortable: false,
      renderCell: (params) => (
        <Select
          size="small"
          value={params.value}
          onChange={(e) => changeStatus(params.row.id, e.target.value)}
          variant="standard"
          fullWidth
        >
          {Object.entries(INVITATION_STATUS).map(([key, text]) => (
            <MenuItem key={key} value={key}>{text}</MenuItem>
          ))}
        </Select>
      ),
    },
    {
      field: 'channel',
      headerName: 'ערוץ',
      width: 110,
      valueFormatter: (value) => label(INVITATION_CHANNEL, value),
    },
    {
      field: 'invitedAt',
      headerName: 'הוזמן',
      width: 140,
      valueFormatter: (value) => formatDateTime(value),
    },
    ...(canDelete ? [{
      field: 'actions',
      type: 'actions',
      headerName: '',
      width: 60,
      getActions: (params) => [
        <GridActionsCellItem
          icon={<DeleteIcon />}
          label="הסרה"
          onClick={() => removeInvitation(params.row.id)}
          color="error"
        />,
      ],
    }] : []),
  ], [canDelete, changeStatus, removeInvitation]);

  if (loading) {
    return <Box sx={{ p: 6, textAlign: 'center' }}><CircularProgress /></Box>;
  }

  if (!event) {
    return (
      <Box sx={{ p: 3 }}>
        <Alert severity="error">המפגש לא נמצא</Alert>
        <Button sx={{ mt: 2 }} onClick={() => navigate('/events')}>חזרה למפגשים</Button>
      </Box>
    );
  }

  return (
    <Box sx={{ p: 3 }}>
      <Button size="small" onClick={() => navigate('/events')} sx={{ mb: 1 }}>
        ← חזרה למפגשים
      </Button>

      <Paper sx={{ p: 3, mb: 2 }}>
        <Stack direction="row" spacing={2} alignItems="center" flexWrap="wrap" useFlexGap>
          <Typography variant="h5" component="h1">{event.title}</Typography>
          <Button size="small" onClick={() => setEditOpen(true)}>עריכה</Button>
          <Chip
            size="small"
            label={label(EVENT_STATUS, event.status)}
            color={EVENT_STATUS_COLOR[event.status] || 'default'}
            variant="outlined"
          />
        </Stack>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
          {formatDateTime(event.startsAt)} · {event.location || 'מיקום לא נקבע'}
        </Typography>
        <Stack direction="row" spacing={3} sx={{ mt: 2 }} flexWrap="wrap" useFlexGap>
          <Typography variant="body2">מוזמנים: <strong>{invitations.length}</strong></Typography>
          <Typography variant="body2">אישרו: <strong>{event.confirmedCount ?? 0}</strong></Typography>
          <Typography variant="body2">הגיעו: <strong>{event.attendedCount ?? 0}</strong></Typography>
          <Typography variant="body2">
            מקומות פנויים: <strong>{event.seatsLeft ?? '—'}</strong>
          </Typography>
        </Stack>
      </Paper>

      {metPairs.length > 0 && (
        <Alert severity="warning" sx={{ mb: 2 }}>
          <AlertTitle>{metPairs.length} צמדים ברשימה כבר נפגשו</AlertTitle>
          <Stack spacing={0.5} sx={{ mt: 1 }}>
            {metPairs.map((pair) => (
              <Typography key={`${pair.firstParticipantId}-${pair.secondParticipantId}`} variant="body2">
                {pair.firstParticipantName} ו{pair.secondParticipantName}
                {metPairDetail(pair)}
              </Typography>
            ))}
          </Stack>
        </Alert>
      )}

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1 }}>
        <Typography variant="h6">רשימת מוזמנים</Typography>
        <Button variant="contained" onClick={() => setInviteOpen(true)}>הוספת מוזמנים</Button>
      </Stack>

      <Paper sx={{ height: 520 }}>
        <DataGrid
          rows={invitations}
          columns={columns}
          disableRowSelectionOnClick
          initialState={{ pagination: { paginationModel: { pageSize: 25 } } }}
          pageSizeOptions={[25, 50]}
        />
      </Paper>

      <EventFormDialog
        open={editOpen}
        onClose={() => setEditOpen(false)}
        event={event}
        onSaved={load}
      />

      <InviteDialog
        open={inviteOpen}
        onClose={() => setInviteOpen(false)}
        eventId={id}
        onInvited={load}
      />
    </Box>
  );
}
