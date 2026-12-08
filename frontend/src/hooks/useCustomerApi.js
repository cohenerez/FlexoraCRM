// src/hooks/useCustomerApi.js
import { useState, useEffect, useCallback } from 'react';

import { apiFetch } from '../api/client';

export const useCustomerApi = () => {
  const [customer, setCustomer] = useState(null);
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const parseDate = (dateString) => {
    if (!dateString) return null;
    try {
      const isoString = dateString.replace(/\.\d{6,}/, (match) => match.slice(0, 4));
      const date = new Date(isoString);
      return isNaN(date.getTime()) ? null : date;
    } catch (err) {
      console.error('Date parsing error:', err);
      return null;
    }
  };

  const fetchCustomer = useCallback(async () => {
    try {
      const data = await apiFetch('/customers/latest');
      setCustomer(data);
      return data;
    } catch (err) {
      setError(err.message);
      return null;
    }
  }, []);

  const fetchLogs = useCallback(async (customerId) => {
    if (!customerId) return;
    try {
      setLogs(await apiFetch(`/customers/${customerId}/logs`));
    } catch (err) {
      setError(err.message);
    }
  }, []);

  const createLog = useCallback(async (customerId, logData) => {
    await apiFetch(`/customers/${customerId}/logs`, {
      method: 'POST',
      body: JSON.stringify(logData),
    });
    await fetchLogs(customerId);
  }, [fetchLogs]);

  const updateCustomer = useCallback(async (id, updatedData) => {
    try {
      const updated = await apiFetch(`/customers/${id}`, {
        method: 'PATCH',
        body: JSON.stringify(updatedData),
      });
      setCustomer(updated);
      return updated;
    } catch (err) {
      console.error('Update failed:', err);
      return null;
    }
  }, []);

  useEffect(() => {
    let isMounted = true;
    const load = async () => {
      setLoading(true);
      const cust = await fetchCustomer();
      if (isMounted && cust) await fetchLogs(cust.id);
      setLoading(false);
    };
    load();
    return () => (isMounted = false);
  }, [fetchCustomer, fetchLogs]);

  return {
    customer,
    logs,
    loading,
    error,
    refreshLogs: () => customer && fetchLogs(customer.id),
    createLog,
    updateCustomer,
    parseDate,
  };
};
