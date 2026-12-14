// src/theme/index.js
import { createTheme } from '@mui/material/styles';
import { heIL as coreHeIL } from '@mui/material/locale';
import { heIL as gridHeIL } from '@mui/x-data-grid/locales';


export const tokens = {
  ink: '#16302B',       // text - near-black with a green cast, so it sits with the brand
  inkMuted: '#64756F',  // secondary text
  brand: '#1A5C52',
  brandDark: '#123F38',
  brandTint: '#E6F0EC', // selected rows, soft fills
  paper: '#FAF9F6',     // page ground, warm rather than grey
  surface: '#FFFFFF',
  line: '#E4E2DB',      // hairline borders, warm to match the ground
  info: '#3A6B8A',
  success: '#4A7C4E',
  warning: '#AE6F1E',
  error: '#8E4A4F',
};

const theme = createTheme(
  {
    direction: 'rtl',

    palette: {
      mode: 'light',
      primary: { main: tokens.brand, dark: tokens.brandDark, contrastText: '#FFFFFF' },
      secondary: { main: tokens.info },
      info: { main: tokens.info },
      success: { main: tokens.success },
      warning: { main: tokens.warning },
      error: { main: tokens.error },
      background: { default: tokens.paper, paper: tokens.surface },
      text: { primary: tokens.ink, secondary: tokens.inkMuted },
      divider: tokens.line,
    },

    shape: { borderRadius: 10 },

    typography: {
      // Rubik ships a Hebrew subset and is bundled with the app rather than
      // fetched from a font CDN, so there is no third-party request on load.
      fontFamily: '"Rubik", "Assistant", "Segoe UI", Arial, sans-serif',
      // Hebrew has no capitals, so hierarchy has to come from size and weight
      // alone - which is also why nothing here is set in caps.
      h1: { fontSize: '2rem', fontWeight: 600, lineHeight: 1.25 },
      h2: { fontSize: '1.625rem', fontWeight: 600, lineHeight: 1.3 },
      h3: { fontSize: '1.375rem', fontWeight: 600, lineHeight: 1.35 },
      h4: { fontSize: '1.25rem', fontWeight: 600, lineHeight: 1.4 },
      h5: { fontSize: '1.125rem', fontWeight: 600, lineHeight: 1.4 },
      h6: { fontSize: '1rem', fontWeight: 600, lineHeight: 1.45 },
      subtitle1: { fontSize: '1rem', fontWeight: 500 },
      subtitle2: { fontSize: '0.875rem', fontWeight: 500 },
      // Hebrew sits better with a little more leading than Latin at the same size.
      body1: { fontSize: '0.9375rem', lineHeight: 1.65 },
      body2: { fontSize: '0.875rem', lineHeight: 1.6 },
      caption: { fontSize: '0.8125rem', lineHeight: 1.5, color: tokens.inkMuted },
      button: { fontWeight: 500, letterSpacing: 0 },
    },

    components: {
      MuiCssBaseline: {
        styleOverrides: {
          body: {
            backgroundColor: tokens.paper,
            WebkitFontSmoothing: 'antialiased',
          },
          '*:focus-visible': {
            outline: `2px solid ${tokens.brand}`,
            outlineOffset: 2,
          },
        },
      },

      MuiButton: {
        defaultProps: { disableElevation: true },
        styleOverrides: {
          root: {
            // MUI shouts button labels in capitals by default. Hebrew has none,
            // so it only ever mangles the odd Latin word that appears.
            textTransform: 'none',
            borderRadius: 8,
            paddingInline: 16,
          },
          sizeSmall: { paddingInline: 12 },
          outlined: { borderColor: tokens.line },
        },
      },

      MuiPaper: {
        styleOverrides: {

          root: { backgroundImage: 'none' },
          outlined: { borderColor: tokens.line },
          elevation1: {
            boxShadow: 'none',
            border: `1px solid ${tokens.line}`,
          },
        },
      },

      MuiAppBar: {
        defaultProps: { elevation: 0, color: 'inherit' },
        styleOverrides: {
          root: {
            backgroundColor: tokens.surface,
            borderBottom: `1px solid ${tokens.line}`,
          },
        },
      },

      MuiTabs: {
        styleOverrides: {
          indicator: { height: 3, borderRadius: 3 },
        },
      },
      MuiTab: {
        styleOverrides: {
          root: {
            textTransform: 'none',
            fontSize: '0.9375rem',
            fontWeight: 500,
            minHeight: 56,
            color: tokens.inkMuted,
            '&.Mui-selected': { color: tokens.brand, fontWeight: 600 },
          },
        },
      },

      MuiChip: {
        styleOverrides: {
          root: { borderRadius: 7, fontWeight: 500 },
          sizeSmall: { height: 24 },
          outlined: { borderColor: tokens.line },
        },
      },

      MuiOutlinedInput: {
        styleOverrides: {
          root: {
            borderRadius: 8,
            backgroundColor: tokens.surface,
            '& fieldset': { borderColor: tokens.line },
          },
        },
      },

      MuiDialog: {
        styleOverrides: {
          paper: {
            borderRadius: 14,
            boxShadow: '0 24px 48px -12px rgba(22, 48, 43, 0.22)',
           '@media (max-width:599.95px)': {
              margin: 0,
              width: '100%',
              maxWidth: '100%',
              maxHeight: '100%',
              height: '100%',
              borderRadius: 0,
            },
          },
        },
      },
      MuiDialogTitle: {
        styleOverrides: { root: { fontSize: '1.25rem', fontWeight: 600 } },
      },

      MuiMenu: {
        styleOverrides: {
          paper: {
            borderRadius: 10,
            border: `1px solid ${tokens.line}`,
            boxShadow: '0 12px 28px -8px rgba(22, 48, 43, 0.18)',
          },
        },
      },

      MuiAlert: {
        styleOverrides: {
          root: { borderRadius: 10, alignItems: 'center' },
          standardWarning: { backgroundColor: '#FBF2E4' },
          standardSuccess: { backgroundColor: '#EBF2EB' },
          standardInfo: { backgroundColor: tokens.brandTint },
          standardError: { backgroundColor: '#F6EAEA' },
        },
      },

      MuiTooltip: {
        styleOverrides: {
          tooltip: {
            backgroundColor: tokens.ink,
            fontSize: '0.8125rem',
            borderRadius: 7,
            paddingInline: 10,
            paddingBlock: 6,
          },
        },
      },

      MuiLinearProgress: {
        styleOverrides: { root: { height: 3, backgroundColor: tokens.brandTint } },
      },

      MuiDataGrid: {
        styleOverrides: {
          root: {
            border: 'none',
            '--DataGrid-rowBorderColor': tokens.line,
            fontSize: '0.9375rem',
          },
          columnHeaders: { borderBottom: `1px solid ${tokens.line}` },
          columnHeader: {
            backgroundColor: tokens.paper,
            '&:focus, &:focus-within': { outline: 'none' },
          },
          columnHeaderTitle: {
            fontWeight: 600,
            fontSize: '0.875rem',
            color: tokens.inkMuted,
          },
          cell: {
            borderBottom: `1px solid ${tokens.line}`,
            '&:focus, &:focus-within': { outline: 'none' },
          },
          row: {
            '&:hover': { backgroundColor: tokens.brandTint },
            '&.Mui-selected': {
              backgroundColor: tokens.brandTint,
              '&:hover': { backgroundColor: tokens.brandTint },
            },
          },
          footerContainer: { borderTop: `1px solid ${tokens.line}` },
          overlay: { backgroundColor: 'transparent' },
        },
      },
    },
  },
  coreHeIL, // Hebrew strings for core components
  gridHeIL, // Hebrew strings for the DataGrid
);

export default theme;
