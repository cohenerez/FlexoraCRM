// src/labels.js
// One place for the Hebrew wording of every enum the API returns.

export const GENDER = {
  MALE: 'גבר',
  FEMALE: 'אישה',
  OTHER: 'אחר',
};

export const PARTICIPANT_STATUS = {
  LEAD: 'ליד',
  ACTIVE: 'פעיל',
  PAUSED: 'בהפסקה',
  BLOCKED: 'חסום',
};

export const PARTICIPANT_STATUS_COLOR = {
  LEAD: 'info',
  ACTIVE: 'success',
  PAUSED: 'warning',
  BLOCKED: 'error',
};

export const PARTICIPANT_SOURCE = {
  META_LEAD_ADS: 'מטא',
  GOOGLE_FORM: 'טופס גוגל',
  WHATSAPP: 'וואטסאפ',
  REFERRAL: 'המלצה',
  MANUAL: 'ידני',
};

export const EVENT_STATUS = {
  DRAFT: 'טיוטה',
  PLANNED: 'מתוכנן',
  OPEN: 'פתוח להרשמה',
  CLOSED: 'סגור',
  HELD: 'התקיים',
  CANCELLED: 'בוטל',
};

export const EVENT_STATUS_COLOR = {
  DRAFT: 'default',
  PLANNED: 'info',
  OPEN: 'success',
  CLOSED: 'warning',
  HELD: 'default',
  CANCELLED: 'error',
};

export const INVITATION_STATUS = {
  INVITED: 'הוזמן',
  CONFIRMED: 'אישר',
  DECLINED: 'סירב',
  WAITLIST: 'רשימת המתנה',
  ATTENDED: 'הגיע',
  NO_SHOW: 'לא הגיע',
  CANCELLED: 'בוטל',
};

export const INVITATION_CHANNEL = {
  WHATSAPP: 'וואטסאפ',
  PHONE: 'טלפון',
  EMAIL: 'מייל',
  IN_PERSON: 'פנים מול פנים',
};

export const PAIRING_STATUS = {
  SUGGESTED: 'הוצע',
  DETAILS_SHARED: 'פרטים הועברו',
  MET: 'נפגשו',
  CONTINUING: 'ממשיכים',
  CLOSED: 'הסתיים',
};

export const PAIRING_STATUS_COLOR = {
  SUGGESTED: 'default',
  DETAILS_SHARED: 'info',
  MET: 'primary',
  CONTINUING: 'success',
  CLOSED: 'default',
};

export const PAIRING_ORIGIN = {
  MATCHMAKER: 'שידוך',
  EVENT: 'נוצר במפגש',
};

export const label = (map, key) => map[key] ?? key ?? '';

export const formatDateTime = (value) =>
  value ? new Date(value).toLocaleString('he-IL', { dateStyle: 'short', timeStyle: 'short' }) : '';

export const formatDate = (value) =>
  value ? new Date(value).toLocaleDateString('he-IL', { dateStyle: 'short' }) : '';
