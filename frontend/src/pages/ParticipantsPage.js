// src/pages/ParticipantsPage.js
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
  Typography,
} from '@mui/material';
import { DataGrid } from '@mui/x-data-grid';

import { useNavigate } from 'react-router-dom';

import { participantsApi } from '../api/resources';
import ParticipantFormDialog from '../components/ParticipantFormDialog';
import {
  GENDER,
  PARTICIPANT_SOURCE,
  PARTICIPANT_STATUS,
  PARTICIPANT_STATUS_COLOR,
  label,
} from '../labels';

const EMPTY_FILTERS = { q: '', gender: '', status: '', city: '', ageMin: '', ageMax: '' };

export default function ParticipantsPage() {
  const navigate = useNavigate();
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [formOpen, setFormOpen] = useState(false);

  const load = useCallback(async (active) => {
    setLoading(true);
    setError(null);
    try {
      setRows(await participantsApi.search(active));
    } catch (err) {
      setError('טעינת המשתתפים נכשלה');
    } finally {
      setLoading(false);
    }
  }, []);

  // Debounced so typing in the search box does not fire a request per keystroke.
  useEffect(() => {
    const timer = setTimeout(() => load(filters), 300);
    return () => clearTimeout(timer);
  }, [filters, load]);

  const set = (field) => (event) => setFilters((prev) => ({ ...prev, [field]: event.target.value }));

  const columns = useMemo(() => [
    { field: 'fullName', headerName: 'שם', flex: 1, minWidth: 140 },
    { field: 'phone', headerName: 'טלפון', width: 130 },
    { field: 'age', headerName: 'גיל', width: 70, type: 'number' },
    {
      field: 'gender',
      headerName: 'מגדר',
      width: 90,
      valueFormatter: (value) => label(GENDER, value),
    },
    { field: 'city', headerName: 'עיר', width: 120 },
    {
      field: 'status',
      headerName: 'סטטוס',
      width: 120,
      renderCell: (params) => (
        <Chip
          size="small"
          label={label(PARTICIPANT_STATUS, params.value)}
          color={PARTICIPANT_STATUS_COLOR[params.value] || 'default'}
          variant="outlined"
        />
      ),
    },
    {
      field: 'source',
      headerName: 'מקור',
      width: 110,
      valueFormatter: (value) => label(PARTICIPANT_SOURCE, value),
    },
  ], []);

  return (
    <Box sx={{ p: 3 }}>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Typography variant="h5" component="h1">משתתפים</Typography>
        <Button variant="contained" onClick={() => setFormOpen(true)}>משתתף חדש</Button>
      </Stack>

      <Paper sx={{ p: 2, mb: 2 }}>
        <Stack direction="row" spacing={2} flexWrap="wrap" useFlexGap>
          <TextField
            label="חיפוש לפי שם או טלפון"
            value={filters.q}
            onChange={set('q')}
            size="small"
            sx={{ minWidth: 220 }}
          />
          <TextField label="עיר" value={filters.city} onChange={set('city')} size="small" sx={{ width: 140 }} />
          <TextField select label="מגדר" value={filters.gender} onChange={set('gender')} size="small" sx={{ width: 120 }}>
            <MenuItem value="">הכול</MenuItem>
            {Object.entries(GENDER).map(([key, text]) => (
              <MenuItem key={key} value={key}>{text}</MenuItem>
            ))}
          </TextField>
          <TextField select label="סטטוס" value={filters.status} onChange={set('status')} size="small" sx={{ width: 140 }}>
            <MenuItem value="">הכול</MenuItem>
            {Object.entries(PARTICIPANT_STATUS).map(([key, text]) => (
              <MenuItem key={key} value={key}>{text}</MenuItem>
            ))}
          </TextField>
          <TextField label="מגיל" value={filters.ageMin} onChange={set('ageMin')} size="small" type="number" sx={{ width: 100 }} />
          <TextField label="עד גיל" value={filters.ageMax} onChange={set('ageMax')} size="small" type="number" sx={{ width: 100 }} />
        </Stack>
      </Paper>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Paper sx={{ height: 560 }}>
        <DataGrid
          rows={rows}
          columns={columns}
          loading={loading}
          disableRowSelectionOnClick
          onRowClick={(params) => navigate(`/participants/${params.row.id}`)}
          sx={{ '& .MuiDataGrid-row': { cursor: 'pointer' } }}
          initialState={{ pagination: { paginationModel: { pageSize: 25 } } }}
          pageSizeOptions={[25, 50, 100]}
        />
      </Paper>

      <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
        {loading ? 'טוען…' : `${rows.length} משתתפים`}
      </Typography>

      <ParticipantFormDialog
        open={formOpen}
        onClose={() => setFormOpen(false)}
        participant={null}
        onSaved={() => load(filters)}
      />
    </Box>
  );
}
