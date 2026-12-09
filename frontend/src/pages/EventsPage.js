// src/pages/EventsPage.js
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Alert, Box, Button, Chip, LinearProgress, Paper, Stack, Typography } from '@mui/material';
import { DataGrid } from '@mui/x-data-grid';
import { useNavigate } from 'react-router-dom';

import { eventsApi } from '../api/resources';
import EventFormDialog from '../components/EventFormDialog';
import { EVENT_STATUS, EVENT_STATUS_COLOR, formatDateTime, label } from '../labels';

export default function EventsPage() {
  const navigate = useNavigate();
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [formOpen, setFormOpen] = useState(false);

  const load = useCallback(() => {
    setLoading(true);
    eventsApi.list()
      .then(setRows)
      .catch(() => setError('טעינת המפגשים נכשלה'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => { load(); }, [load]);

  const columns = useMemo(() => [
    { field: 'title', headerName: 'מפגש', flex: 1, minWidth: 180 },
    {
      field: 'startsAt',
      headerName: 'מועד',
      width: 150,
      valueFormatter: (value) => formatDateTime(value),
    },
    { field: 'location', headerName: 'מיקום', flex: 1, minWidth: 160 },
    {
      field: 'status',
      headerName: 'סטטוס',
      width: 130,
      renderCell: (params) => (
        <Chip
          size="small"
          label={label(EVENT_STATUS, params.value)}
          color={EVENT_STATUS_COLOR[params.value] || 'default'}
          variant="outlined"
        />
      ),
    },
    { field: 'confirmedCount', headerName: 'אישרו', width: 80, type: 'number' },
    { field: 'attendedCount', headerName: 'הגיעו', width: 80, type: 'number' },
    { field: 'capacity', headerName: 'קיבולת', width: 80, type: 'number' },
    {
      field: 'seatsLeft',
      headerName: 'מקומות פנויים',
      width: 120,
      type: 'number',
      valueFormatter: (value) => (value === null || value === undefined ? '—' : value),
    },
  ], []);

  return (
    <Box sx={{ p: 3 }}>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Typography variant="h5" component="h1">מפגשים</Typography>
        <Button variant="contained" onClick={() => setFormOpen(true)}>מפגש חדש</Button>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Paper sx={{ height: 520 }}>
        {loading && <LinearProgress />}
        <DataGrid
          rows={rows}
          columns={columns}
          loading={loading}
          onRowClick={(params) => navigate(`/events/${params.id}`)}
          sx={{ '& .MuiDataGrid-row': { cursor: 'pointer' } }}
          disableRowSelectionOnClick
          initialState={{ pagination: { paginationModel: { pageSize: 25 } } }}
          pageSizeOptions={[25, 50]}
        />
      </Paper>

      <EventFormDialog open={formOpen} onClose={() => setFormOpen(false)} event={null} onSaved={load} />
    </Box>
  );
}
