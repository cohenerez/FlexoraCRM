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
import WhatsAppIcon from '@mui/icons-material/WhatsApp';
import { DataGrid, GridActionsCellItem } from '@mui/x-data-grid';
import { useNavigate, useParams } from 'react-router-dom';

import { eventsApi, invitationsApi } from '../api/resources';
import useIsPhone from '../hooks/useIsPhone';
import {
  EVENT_STATUS,
  EVENT_STATUS_COLOR,
  GENDER,
  INVITATION_CHANNEL,
  INVITATION_STATUS,
  formatDateTime,
  formatRange,
  plural,
  label,
} from '../labels';
import BulkWhatsAppDialog from '../components/BulkWhatsAppDialog';
import EventFormDialog from '../components/EventFormDialog';
import RefreshBar from '../components/RefreshBar';
import useLoader from '../hooks/useLoader';
import SmsInvitesDialog from '../components/SmsInvitesDialog';
import { messages, openWhatsApp } from '../whatsapp';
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

// What a phone keeps. The person and what state they are in survive;
// everything else is a column you can see on a laptop.
const PHONE_COLUMNS = { participantPhone: false, participantAge: false, participantGender: false, participantCity: false, channel: false, invitedAt: false };

export default function EventDetailPage() {
  const isPhone = useIsPhone();
  const { id } = useParams();
  const navigate = useNavigate();

  const [event, setEvent] = useState(null);
  const [invitations, setInvitations] = useState([]);
  const [metPairs, setMetPairs] = useState([]);
  const [error, setError] = useState(null);
  const [inviteOpen, setInviteOpen] = useState(false);
  const [bulkOpen, setBulkOpen] = useState(false);
  const [smsOpen, setSmsOpen] = useState(false);
  const { loading, refreshing, run } = useLoader();
  const [editOpen, setEditOpen] = useState(false);

  const load = useCallback(() => run(async () => {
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
  }), [run, id]);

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
    { field: 'participantName', headerName: 'שם', flex: 1, minWidth: isPhone ? 110 : 140 },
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
      width: isPhone ? 120 : 160,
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
    {
      field: 'actions',
      type: 'actions',
      headerName: '',
      width: 88,
      getActions: (params) => [
        <GridActionsCellItem
          icon={<WhatsAppIcon />}
          label="וואטסאפ"
          onClick={() => openWhatsApp(
            params.row.participantPhone,
            messages.invite(
              params.row.participantName,
              event.title,
              formatDateTime(event.startsAt),
              event.location,
            ),
          )}
          disabled={!params.row.participantPhone}
        />,
        <GridActionsCellItem
          icon={<DeleteIcon />}
          label="הסרה"
          onClick={() => removeInvitation(params.row.id)}
          color="error"
        />,
      ],
    },
  ], [changeStatus, removeInvitation, event, isPhone]);

  if (loading) {
    return <Box sx={{ p: 6, textAlign: 'center' }}><CircularProgress /></Box>;
  }

  if (!event) {
    return (
      <Box>
        <Alert severity="error">המפגש לא נמצא</Alert>
        <Button sx={{ mt: 2 }} onClick={() => navigate('/events')}>חזרה למפגשים</Button>
      </Box>
    );
  }

  // A met-pair names participants, while removal works on invitations, so the
  // banner needs the bridge between the two.
  const invitationIdOf = (participantId) =>
    invitations.find((guest) => guest.participantId === participantId)?.id;

  // Flagged, not forbidden. The range on an event is Efrat's guideline, and
  // she is entitled to invite someone just outside it on purpose - she should
  // just be able to see that she did.
  const outsideRange = (event.targetAgeMin || event.targetAgeMax)
    ? invitations.filter((guest) => guest.participantAge != null
        && ((event.targetAgeMin && guest.participantAge < event.targetAgeMin)
          || (event.targetAgeMax && guest.participantAge > event.targetAgeMax)))
    : [];

  return (
    <Box>
      <RefreshBar active={refreshing} />

      <Button size="small" onClick={() => navigate('/events')} sx={{ mb: 2, mr: -1.5 }}>
        חזרה למפגשים
      </Button>

      <Paper variant="outlined" sx={{ p: 3.5, mb: 3 }}>
        <Stack direction="row" spacing={2} alignItems="center" flexWrap="wrap" useFlexGap>
          <Typography variant="h2" component="h1">{event.title}</Typography>
          <Chip
            size="small"
            label={label(EVENT_STATUS, event.status)}
            color={EVENT_STATUS_COLOR[event.status] || 'default'}
            variant="outlined"
          />
          <Box sx={{ flexGrow: 1 }} />
          <Button size="small" variant="outlined" onClick={() => setEditOpen(true)}>עריכה</Button>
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

      {outsideRange.length > 0 && (
        <Alert severity="warning" sx={{ mb: 2 }}>
          <AlertTitle>
            {plural(outsideRange.length, 'מוזמן אחד', 'מוזמנים')} מחוץ לטווח הגילאים
            של המפגש ({formatRange(event.targetAgeMin, event.targetAgeMax)})
          </AlertTitle>
          <Stack direction="row" spacing={1} sx={{ mt: 1 }} flexWrap="wrap" useFlexGap>
            {outsideRange.map((guest) => (
              <Chip
                key={guest.id}
                size="small"
                variant="outlined"
                label={`${guest.participantName} · ${guest.participantAge}`}
                onDelete={() => removeInvitation(guest.id)}
                deleteIcon={<DeleteIcon fontSize="small" />}
              />
            ))}
          </Stack>
        </Alert>
      )}

      {metPairs.length > 0 && (
        <Alert severity="warning" sx={{ mb: 2 }}>
          <AlertTitle>
            {plural(metPairs.length, 'צמד אחד', 'צמדים')} ברשימה כבר נפגשו
          </AlertTitle>
          <Stack spacing={1} sx={{ mt: 1 }}>
            {metPairs.map((pair) => (
              <Stack
                key={`${pair.firstParticipantId}-${pair.secondParticipantId}`}
                direction="row"
                spacing={1}
                alignItems="center"
                flexWrap="wrap"
                useFlexGap
              >
                {/* Either one resolves the overlap, so both are offered and
                    neither is presented as the one who should go. */}
                <Chip
                  size="small"
                  variant="outlined"
                  label={pair.firstParticipantName}
                  onDelete={invitationIdOf(pair.firstParticipantId)
                    ? () => removeInvitation(invitationIdOf(pair.firstParticipantId))
                    : undefined}
                  deleteIcon={<DeleteIcon fontSize="small" />}
                />
                <Typography variant="body2" component="span">ו־</Typography>
                <Chip
                  size="small"
                  variant="outlined"
                  label={pair.secondParticipantName}
                  onDelete={invitationIdOf(pair.secondParticipantId)
                    ? () => removeInvitation(invitationIdOf(pair.secondParticipantId))
                    : undefined}
                  deleteIcon={<DeleteIcon fontSize="small" />}
                />
                <Typography variant="body2" color="text.secondary" component="span">
                  {metPairDetail(pair)}
                </Typography>
              </Stack>
            ))}
          </Stack>
        </Alert>
      )}

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1 }}>
        <Typography variant="h6">רשימת מוזמנים</Typography>
        <Button
          variant="outlined"
          disabled={invitations.length === 0}
          onClick={() => setSmsOpen(true)}
        >
          הזמנות ב‑SMS
        </Button>
        <Button
          variant="outlined"
          disabled={invitations.length === 0}
          onClick={() => setBulkOpen(true)}
        >
          וואטסאפ
        </Button>
        <Button variant="contained" onClick={() => setInviteOpen(true)}>הוספת מוזמנים</Button>
      </Stack>

      <Paper sx={{ height: 520 }}>
        <DataGrid
          columnVisibilityModel={isPhone ? PHONE_COLUMNS : undefined}
          disableColumnMenu={isPhone}
          disableColumnSorting={isPhone}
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

      <SmsInvitesDialog
        open={smsOpen}
        onClose={() => setSmsOpen(false)}
        event={event}
        onChanged={load}
      />

      <BulkWhatsAppDialog
        open={bulkOpen}
        onClose={() => setBulkOpen(false)}
        guests={invitations}
        event={event}
      />

      <InviteDialog
        open={inviteOpen}
        onClose={() => setInviteOpen(false)}
        eventId={id}
        event={event}
        onInvited={load}
      />
    </Box>
  );
}
