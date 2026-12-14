// src/hooks/useIsPhone.js
import { useMediaQuery, useTheme } from '@mui/material';


export default function useIsPhone() {
  const theme = useTheme();
  return useMediaQuery(theme.breakpoints.down('sm'));
}
