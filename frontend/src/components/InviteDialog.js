// src/components/InviteDialog.js
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
  Tooltip,
} from '@mui/material';
import WarningAmberIcon from '@mui/icons-material/WarningAmber';
import { DataGrid } from '@mui/x-data-grid';

import { eventsApi } from '../api/resources';
import { GENDER, INVITATION_CHANNEL, formatRange, label } from '../labels';

/**
 * Picks people to add to an event.
 *
 * The candidates endpoint already excludes everyone on the guest list and
 * everyone who must never be invited, and tells us how many of the current
 * guests each person has met before.
 */
export default function InviteDialog({ open, onClose, eventId, event, onInvited }) {
  const [rows, setRows] = useState([]);
  const [selection, setSelection] = useState({ type: 'include', ids: new Set() });
  const [channel, setChannel] = useState('WHATSAPP');
  const [filters, setFilters] = useState({ q: '', gender: '', ageMin: '', ageMax: '' });
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  // DataGrid v8 reports selection as {type, ids}. With type 'exclude' the set
  // holds the rows that are NOT selected, which is what "select all" produces.
  const selectedIds = useMemo(() => {
    if (selection.type === 'exclude') {
      return rows.filter((person) => !selection.ids.has(person.id)).map((person) => person.id);
    }
    return Array.from(selection.ids);
  }, [selection, rows]);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setRows(await eventsApi.candidates(eventId, filters));
    } catch (err) {
      setError('טעינת המועמדים נכשלה');
    } finally {
      setLoading(false);
    }
  }, [eventId, filters]);

  useEffect(() => {
    if (!open) return undefined;
    const timer = setTimeout(load, 300);
    return () => clearTimeout(timer);
  }, [open, load]);

  const set = (field) => (changeEvent) =>
    setFilters((prev) => ({ ...prev, [field]: changeEvent.target.value }));

  // The server already narrows to the event's age range when the age boxes are
  // empty. Saying so is the difference between "there is nobody" and "there is
  // nobody in this range", which are very different problems.
  const targetRange = event && (event.targetAgeMin || event.targetAgeMax)
    ? formatRange(event.targetAgeMin, event.targetAgeMax)
    : null;
  const narrowed = Boolean(targetRange) && !filters.ageMin && !filters.ageMax;

  const handleInvite = async () => {
    setSaving(true);
    setError(null);
    try {
      await eventsApi.invite(eventId, selectedIds.map(Number), channel);
      setSelection({ type: 'include', ids: new Set() });
      onInvited();
      onClose();
    } catch (err) {
      setError('ההזמנה נכשלה');
    } finally {
      setSaving(false);
    }
  };

  const columns = useMemo(() => [
    { field: 'fullName', headerName: 'שם', flex: 1, minWidth: 140 },
    { field: 'age', headerName: 'גיל', width: 70, type: 'number' },
    {
      field: 'gender',
      headerName: 'מגדר',
      width: 90,
      valueFormatter: (value) => label(GENDER, value),
    },
    { field: 'city', headerName: 'עיר', width: 120 },
    { field: 'phone', headerName: 'טלפון', width: 130 },
    {
      field: 'metGuests',
      headerName: 'כבר נפגש/ה',
      width: 130,
      renderCell: (params) => (params.value > 0 ? (
        <Tooltip title={`כבר נפגש/ה עם ${params.value} מהמוזמנים ברשימה`}>
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 0.5, color: 'warning.main' }}>
            <WarningAmberIcon fontSize="small" />
            {params.value}
          </Box>
        </Tooltip>
      ) : null),
    },
  ], []);

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="md">
      <DialogTitle>הוספת מוזמנים</DialogTitle>
      <DialogContent>
        <Stack direction="row" spacing={2} flexWrap="wrap" useFlexGap sx={{ mb: 2, mt: 1 }}>
          <TextField label="חיפוש" value={filters.q} onChange={set('q')} size="small" sx={{ minWidth: 180 }} />
          <TextField select label="מגדר" value={filters.gender} onChange={set('gender')} size="small" sx={{ width: 120 }}>
            <MenuItem value="">הכול</MenuItem>
            {Object.entries(GENDER).map(([key, text]) => (
              <MenuItem key={key} value={key}>{text}</MenuItem>
            ))}
          </TextField>
          <TextField label="מגיל" value={filters.ageMin} onChange={set('ageMin')} size="small" type="number" sx={{ width: 100 }} />
          <TextField label="עד גיל" value={filters.ageMax} onChange={set('ageMax')} size="small" type="number" sx={{ width: 100 }} />
          <TextField select label="ערוץ" value={channel} onChange={(e) => setChannel(e.target.value)} size="small" sx={{ width: 150 }}>
            {Object.entries(INVITATION_CHANNEL).map(([key, text]) => (
              <MenuItem key={key} value={key}>{text}</MenuItem>
            ))}
          </TextField>
        </Stack>

        {narrowed && (
          <Alert severity="info" sx={{ mb: 2 }}>
            מוצגים רק מועמדים בטווח הגילאים של המפגש ({targetRange}). כדי לראות
            אחרים, מלאי את שדות הגיל.
          </Alert>
        )}

        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

        <div style={{ height: 420 }}>
          <DataGrid
            rows={rows}
            columns={columns}
            loading={loading}
            checkboxSelection
            disableRowSelectionOnClick
            rowSelectionModel={selection}
            onRowSelectionModelChange={setSelection}
            initialState={{ pagination: { paginationModel: { pageSize: 25 } } }}
            pageSizeOptions={[25, 50]}
          />
        </div>
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={onClose}>ביטול</Button>
        <Button
          variant="contained"
          onClick={handleInvite}
          disabled={saving || selectedIds.length === 0}
        >
          {saving ? 'מוסיף…' : `הוספה (${selectedIds.length})`}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
