// src/pages/EventsPage.js
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Alert, Box, Button, Chip, Paper } from '@mui/material';
import { DataGrid } from '@mui/x-data-grid';
import { useNavigate } from 'react-router-dom';

import { eventsApi } from '../api/resources';
import useIsPhone from '../hooks/useIsPhone';
import PageHeader from '../components/PageHeader';
import RefreshBar from '../components/RefreshBar';
import EventFormDialog from '../components/EventFormDialog';
import { EVENT_STATUS, EVENT_STATUS_COLOR, formatDateTime, label } from '../labels';

// What a phone keeps. The person and what state they are in survive;
// everything else is a column you can see on a laptop.
const PHONE_COLUMNS = { location: false, confirmedCount: false, attendedCount: false, capacity: false, seatsLeft: false };

export default function EventsPage() {
  const isPhone = useIsPhone();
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
      width: isPhone ? 118 : 150,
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
  ], [isPhone]);

  return (
    <Box>
      <PageHeader
        title="מפגשים"
        subtitle={rows.length ? `${rows.length} מפגשים` : undefined}
      >
        <Button variant="contained" onClick={() => setFormOpen(true)}>מפגש חדש</Button>
      </PageHeader>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Paper variant="outlined" sx={{ height: 560, overflow: 'hidden' }}>
        <RefreshBar active={loading} />
        <DataGrid
          columnVisibilityModel={isPhone ? PHONE_COLUMNS : undefined}
          disableColumnMenu={isPhone}
          disableColumnSorting={isPhone}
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
