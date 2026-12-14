// src/pages/TasksPage.js
import React, { useCallback, useEffect, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Paper,
  Tab,
  Tabs,
} from '@mui/material';

import { tasksApi } from '../api/resources';
import PageHeader from '../components/PageHeader';
import RefreshBar from '../components/RefreshBar';
import TaskFormDialog from '../components/TaskFormDialog';
import TaskList from '../components/TaskList';

const FILTERS = [
  { value: 'OPEN', label: 'פתוחות' },
  { value: 'DONE', label: 'בוצעו' },
  { value: '', label: 'הכול' },
];

export default function TasksPage() {
  const [tasks, setTasks] = useState([]);
  const [filter, setFilter] = useState('OPEN');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [formOpen, setFormOpen] = useState(false);

  const load = useCallback(() => {
    setLoading(true);
    tasksApi.list(filter ? { status: filter } : {})
      .then((data) => { setTasks(data); setError(null); })
      .catch(() => setError('טעינת המשימות נכשלה'))
      .finally(() => setLoading(false));
  }, [filter]);

  useEffect(() => { load(); }, [load]);

  const toggle = (task) => {
    // Move it in place first so ticking feels immediate; the reload that
    // follows puts it in the right list.
    setTasks((prev) => prev.map((item) => (item.id === task.id
      ? { ...item, status: item.status === 'DONE' ? 'OPEN' : 'DONE' }
      : item)));
    tasksApi.toggle(task.id)
      .then(load)
      .catch(() => { setError('עדכון המשימה נכשל'); load(); });
  };

  const remove = (task) => {
    tasksApi.remove(task.id)
      .then(load)
      .catch(() => setError('מחיקת המשימה נכשלה'));
  };

  const openCount = tasks.filter((task) => task.status === 'OPEN').length;
  const overdueCount = tasks.filter((task) => task.overdue).length;

  const subtitle = filter === 'OPEN' && openCount
    ? (overdueCount ? `${openCount} פתוחות, ${overdueCount} באיחור` : `${openCount} פתוחות`)
    : undefined;

  return (
    <Box sx={{ maxWidth: 860 }}>
      <PageHeader title="משימות" subtitle={subtitle}>
        <Button variant="contained" onClick={() => setFormOpen(true)}>משימה חדשה</Button>
      </PageHeader>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Tabs
        value={filter}
        onChange={(event, value) => setFilter(value)}
        sx={{ mb: 1, minHeight: 40 }}
      >
        {FILTERS.map((item) => (
          <Tab key={item.value} value={item.value} label={item.label} sx={{ minHeight: 40 }} />
        ))}
      </Tabs>

      <Paper variant="outlined" sx={{ overflow: 'hidden' }}>
        <RefreshBar active={loading} />
        <TaskList
          tasks={tasks}
          onToggle={toggle}
          onDelete={remove}
          emptyText={filter === 'OPEN' ? 'אין משימות פתוחות. יום נקי.' : 'אין משימות להצגה.'}
        />
      </Paper>

      <TaskFormDialog open={formOpen} onClose={() => setFormOpen(false)} onSaved={load} />
    </Box>
  );
}
