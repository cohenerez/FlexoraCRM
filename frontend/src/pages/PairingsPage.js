// src/pages/PairingsPage.js
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  MenuItem,
  Paper,
  Stack,
  TextField,
  IconButton,
  ToggleButton,
  ToggleButtonGroup,
  Tooltip,
} from '@mui/material';
import ViewKanbanOutlinedIcon from '@mui/icons-material/ViewKanbanOutlined';
import ViewListOutlinedIcon from '@mui/icons-material/ViewListOutlined';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import CloseIcon from '@mui/icons-material/Close';
import { DataGrid } from '@mui/x-data-grid';

import { pairingsApi } from '../api/resources';
import useIsPhone from '../hooks/useIsPhone';
import PageHeader from '../components/PageHeader';
import RefreshBar from '../components/RefreshBar';
import Person from '../components/Person';
import PairingBoard from '../components/PairingBoard';
import PairingFormDialog from '../components/PairingFormDialog';
import PairingMetDialog from '../components/PairingMetDialog';
import PairingShareDialog from '../components/PairingShareDialog';
import {
  PAIRING_ORIGIN,
  PAIRING_STATUS,
  PAIRING_STATUS_COLOR,
  formatDateTime,
  label,
} from '../labels';

// Which view Efrat left it on. Trivial, but she opens this screen every day
// and being bounced back to the other one each time is a small daily annoyance.
const VIEW_KEY = 'flexora.pairings.view';

function storedView() {
  try {
    return window.localStorage.getItem(VIEW_KEY) === 'list' ? 'list' : 'board';
  } catch {
    return 'board';
  }
}

function rememberView(view) {
  try {
    window.localStorage.setItem(VIEW_KEY, view);
  } catch {
    /* private browsing, or storage full - the view still works */
  }
}

const NEXT_STATUS = {
  SUGGESTED: 'DETAILS_SHARED',
  DETAILS_SHARED: 'MET',
  MET: 'CONTINUING',
};

// What a phone keeps. The person and what state they are in survive;
// everything else is a column you can see on a laptop.
const PHONE_COLUMNS = {
  participantBName: false,
  origin: false,
  sourceEventTitle: false,
  detailsSharedAt: false,
};

export default function PairingsPage() {
  const isPhone = useIsPhone();
  const [rows, setRows] = useState([]);
  const [view, setView] = useState(storedView);
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState(null);
  const [formOpen, setFormOpen] = useState(false);
  const [sharing, setSharing] = useState(null);
  const [meeting, setMeeting] = useState(null);

  // The board is the filter - every stage is a column - so it always asks for
  // the whole set and the dropdown only exists in the list.
  const load = useCallback(() => {
    setLoading(true);
    const filters = view === 'board' ? {} : (status ? { status } : {});
    pairingsApi.list(filters)
      .then((data) => { setRows(data); setError(null); })
      .catch(() => setError('טעינת השידוכים נכשלה'))
      .finally(() => setLoading(false));
  }, [status, view]);

  useEffect(() => { load(); }, [load]);

  /**
   * Writing a stage change.
   *
   * The card moves first and the server is told after: on a board the whole
   * point is that the gesture and the result are the same moment. If the save
   * fails the card goes back where it came from and says so, which is honest
   * and takes nothing away from the ninety-nine times it works.
   */
  const applyMove = useCallback((row, next, extra) => {
    setNotice(null);
    setRows((current) => current.map((item) => (
      item.id === row.id ? { ...item, status: next, ...extra } : item
    )));
    pairingsApi.update(row.id, { status: next, ...extra })
      .then((saved) => setRows((current) => current.map((item) => (
        item.id === saved.id ? saved : item
      ))))
      .catch(() => {
        setRows((current) => current.map((item) => (
          item.id === row.id ? { ...item, status: row.status, metOn: row.metOn } : item
        )));
        setNotice('העברת השידוך נכשלה');
      });
  }, []);

  /**
   * Every stage change in both views comes through here, so the two stages
   * that are more than a label behave the same whichever view you are in.
   */
  const move = useCallback((row, next) => {
    if (!next || next === row.status) return;

    // Passing on phone numbers is not a status change, it is two messages
    // being sent. First time through it goes via its own dialog.
    if (next === 'DETAILS_SHARED' && !row.detailsSharedAt) {
      setSharing(row);
      return;
    }

    // Both of these stages assert that a meeting happened, and the date is
    // the only part of that which survives the pairing being closed.
    if ((next === 'MET' || next === 'CONTINUING') && !row.metOn) {
      setMeeting({ row, next });
      return;
    }

    applyMove(row, next);
  }, [applyMove]);

  const advance = useCallback((row) => move(row, NEXT_STATUS[row.status]), [move]);

  const close = useCallback((row) => move(row, 'CLOSED'), [move]);

  const columns = useMemo(() => [
    {
      field: 'participantAName',
      // The cell carries both people once the second column is gone.
      headerName: isPhone ? 'שידוך' : 'צד א׳',
      flex: 1,
      minWidth: isPhone ? 130 : 200,
      renderCell: (params) => (
        <Person
          name={params.value}
          detail={isPhone
            ? `עם ${params.row.participantBName}`
            : params.row.participantACity}
        />
      ),
    },
    {
      field: 'participantBName',
      headerName: 'צד ב׳',
      flex: 1,
      minWidth: isPhone ? 130 : 200,
      renderCell: (params) => (
        <Person name={params.value} detail={params.row.participantBCity} />
      ),
    },
    {
      field: 'status',
      headerName: 'סטטוס',
      width: 130,
      renderCell: (params) => (
        <Chip
          size="small"
          label={label(PAIRING_STATUS, params.value)}
          color={PAIRING_STATUS_COLOR[params.value] || 'default'}
          variant="outlined"
        />
      ),
    },
    {
      field: 'origin',
      headerName: 'מקור',
      width: 120,
      valueFormatter: (value) => label(PAIRING_ORIGIN, value),
    },
    {
      field: 'sourceEventTitle',
      headerName: 'מפגש מקור',
      flex: 1,
      minWidth: 140,
      valueFormatter: (value) => value || '—',
    },
    {
      field: 'detailsSharedAt',
      headerName: 'פרטים הועברו',
      width: 150,
      valueFormatter: (value) => (value ? formatDateTime(value) : '—'),
    },
    {
      field: 'actions',
      headerName: '',
      width: isPhone ? 92 : 210,
      sortable: false,
      filterable: false,
      renderCell: (params) => {
        const next = NEXT_STATUS[params.row.status];
        // Written out on a laptop, where the words fit and say exactly what
        // the next step is; on a phone the same two actions become icons.
        return (
          <Stack direction="row" spacing={isPhone ? 0 : 1}>
            {next && (
              <Tooltip title={`סימון כ${label(PAIRING_STATUS, next)}`}>
                {isPhone ? (
                  <IconButton size="small" onClick={() => advance(params.row)}>
                    <ArrowBackIcon fontSize="small" />
                  </IconButton>
                ) : (
                  <Button size="small" onClick={() => advance(params.row)}>
                    {label(PAIRING_STATUS, next)}
                  </Button>
                )}
              </Tooltip>
            )}
            {params.row.status !== 'CLOSED' && (
              isPhone ? (
                <Tooltip title="סגירה">
                  <IconButton size="small" onClick={() => close(params.row)}>
                    <CloseIcon fontSize="small" />
                  </IconButton>
                </Tooltip>
              ) : (
                <Button size="small" color="inherit" onClick={() => close(params.row)}>
                  סגירה
                </Button>
              )
            )}
          </Stack>
        );
      },
    },
  ], [advance, close, isPhone]);

  return (
    <Box>
      <PageHeader
        title="שידוכים"
        subtitle={rows.length ? `${rows.length} שידוכים` : undefined}
      >
        <ToggleButtonGroup
          size="small"
          exclusive
          value={view}
          onChange={(event, next) => {
            if (!next) return;
            setView(next);
            rememberView(next);
          }}
        >
          <ToggleButton value="board" aria-label="תצוגת לוח" sx={{ gap: 0.75 }}>
            <ViewKanbanOutlinedIcon fontSize="small" />
            לוח
          </ToggleButton>
          <ToggleButton value="list" aria-label="תצוגת רשימה" sx={{ gap: 0.75 }}>
            <ViewListOutlinedIcon fontSize="small" />
            רשימה
          </ToggleButton>
        </ToggleButtonGroup>

        {view === 'list' && (
          <TextField
            select
            size="small"
            label="סטטוס"
            value={status}
            onChange={(event) => setStatus(event.target.value)}
            sx={{ minWidth: 160 }}
          >
            <MenuItem value="">הכול</MenuItem>
            {Object.entries(PAIRING_STATUS).map(([key, text]) => (
              <MenuItem key={key} value={key}>{text}</MenuItem>
            ))}
          </TextField>
        )}

        <Button variant="contained" onClick={() => setFormOpen(true)}>שידוך חדש</Button>
      </PageHeader>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {notice && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setNotice(null)}>{notice}</Alert>}

      <RefreshBar active={loading} />

      {view === 'board' ? (
        <PairingBoard pairings={rows} onMove={move} />
      ) : (
      <Paper variant="outlined" sx={{ height: 580, overflow: 'hidden' }}>
        <DataGrid
          columnVisibilityModel={isPhone ? PHONE_COLUMNS : undefined}
          disableColumnMenu={isPhone}
          disableColumnSorting={isPhone}
          rows={rows}
          columns={columns}
          rowHeight={60}
          loading={loading}
          disableRowSelectionOnClick
          initialState={{ pagination: { paginationModel: { pageSize: 25 } } }}
          pageSizeOptions={[25, 50, 100]}
        />
      </Paper>
      )}

      <PairingFormDialog
        open={formOpen}
        onClose={() => setFormOpen(false)}
        onSaved={load}
      />

      <PairingMetDialog
        open={Boolean(meeting)}
        pairing={meeting?.row}
        nextStatus={meeting?.next}
        onCancel={() => setMeeting(null)}
        onConfirm={(date) => {
          const pending = meeting;
          setMeeting(null);
          if (pending) applyMove(pending.row, pending.next, date ? { metOn: date } : undefined);
        }}
      />

      <PairingShareDialog
        open={Boolean(sharing)}
        pairing={sharing}
        onClose={() => setSharing(null)}
        onShared={load}
      />
    </Box>
  );
}
