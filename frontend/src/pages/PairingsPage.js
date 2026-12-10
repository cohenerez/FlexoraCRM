// src/pages/PairingsPage.js
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  LinearProgress,
  MenuItem,
  Paper,
  Stack,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import { DataGrid } from '@mui/x-data-grid';

import { pairingsApi } from '../api/resources';
import PairingFormDialog from '../components/PairingFormDialog';
import {
  PAIRING_ORIGIN,
  PAIRING_STATUS,
  PAIRING_STATUS_COLOR,
  formatDateTime,
  label,
} from '../labels';

const NEXT_STATUS = {
  SUGGESTED: 'DETAILS_SHARED',
  DETAILS_SHARED: 'MET',
  MET: 'CONTINUING',
};

export default function PairingsPage() {
  const [rows, setRows] = useState([]);
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState(null);
  const [formOpen, setFormOpen] = useState(false);

  const load = useCallback(() => {
    setLoading(true);
    pairingsApi.list(status ? { status } : {})
      .then((data) => { setRows(data); setError(null); })
      .catch(() => setError('טעינת השידוכים נכשלה'))
      .finally(() => setLoading(false));
  }, [status]);

  useEffect(() => { load(); }, [load]);

  const advance = useCallback((row) => {
    const next = NEXT_STATUS[row.status];
    if (!next) return;
    const call = next === 'DETAILS_SHARED'
      ? pairingsApi.shareDetails(row.id)
      : pairingsApi.update(row.id, { status: next });
    call
      .then(() => { setNotice(null); load(); })
      .catch(() => setNotice('עדכון הסטטוס נכשל'));
  }, [load]);

  const close = useCallback((row) => {
    pairingsApi.update(row.id, { status: 'CLOSED' })
      .then(() => { setNotice(null); load(); })
      .catch(() => setNotice('סגירת השידוך נכשלה'));
  }, [load]);

  const columns = useMemo(() => [
    {
      field: 'participantAName',
      headerName: 'צד א׳',
      flex: 1,
      minWidth: 140,
    },
    {
      field: 'participantBName',
      headerName: 'צד ב׳',
      flex: 1,
      minWidth: 140,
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
      width: 210,
      sortable: false,
      filterable: false,
      renderCell: (params) => {
        const next = NEXT_STATUS[params.row.status];
        return (
          <Stack direction="row" spacing={1}>
            {next && (
              <Tooltip title={`סימון כ${label(PAIRING_STATUS, next)}`}>
                <Button size="small" onClick={() => advance(params.row)}>
                  {label(PAIRING_STATUS, next)}
                </Button>
              </Tooltip>
            )}
            {params.row.status !== 'CLOSED' && (
              <Button size="small" color="inherit" onClick={() => close(params.row)}>
                סגירה
              </Button>
            )}
          </Stack>
        );
      },
    },
  ], [advance, close]);

  return (
    <Box sx={{ p: 3 }}>
      <Stack direction="row" alignItems="center" sx={{ mb: 2 }} spacing={2}>
        <Typography variant="h5" component="h1">שידוכים</Typography>
        <Box sx={{ flexGrow: 1 }} />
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
        <Button variant="contained" onClick={() => setFormOpen(true)}>שידוך חדש</Button>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {notice && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setNotice(null)}>{notice}</Alert>}

      {loading && <LinearProgress sx={{ mb: 1 }} />}

      <Paper sx={{ height: 560 }}>
        <DataGrid
          rows={rows}
          columns={columns}
          loading={loading}
          disableRowSelectionOnClick
          initialState={{ pagination: { paginationModel: { pageSize: 25 } } }}
          pageSizeOptions={[25, 50, 100]}
        />
      </Paper>

      <PairingFormDialog
        open={formOpen}
        onClose={() => setFormOpen(false)}
        onSaved={load}
      />
    </Box>
  );
}
