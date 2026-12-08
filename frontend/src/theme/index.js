// src/theme/index.js
import { createTheme } from '@mui/material/styles';
import { heIL as coreHeIL } from '@mui/material/locale';
import { heIL as gridHeIL } from '@mui/x-data-grid/locales';

/**
 * Hebrew, right-to-left theme.
 *
 * direction: 'rtl' tells MUI components which way to lay out; the actual CSS
 * flipping is done by the Emotion cache in ./rtlCache. Both are required, and
 * so is dir="rtl" on <html> in public/index.html.
 */
const theme = createTheme(
  {
    direction: 'rtl',
    typography: {
      // Roboto carries no Hebrew glyphs, so Hebrew would fall back per device.
      fontFamily: '"Rubik", "Assistant", "Segoe UI", "Arial", sans-serif',
    },
  },
  coreHeIL, // Hebrew strings for core components
  gridHeIL, // Hebrew strings for the DataGrid
);

export default theme;
