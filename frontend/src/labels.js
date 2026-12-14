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

export const TASK_STATUS = {
  OPEN: 'פתוחה',
  DONE: 'בוצעה',
};

export const TASK_PRIORITY = {
  LOW: 'נמוכה',
  NORMAL: 'רגילה',
  HIGH: 'גבוהה',
};

export const TASK_PRIORITY_COLOR = {
  LOW: 'default',
  NORMAL: 'default',
  HIGH: 'warning',
};

/**
 * Hebrew counts differently at one: "מוזמן אחד", not "1 מוזמנים". Takes the
 * singular and plural forms and picks, with the number isolated so it does not
 * get reordered beside the words.
 */
export const plural = (count, one, many) => (count === 1 ? one : `${ltr(count)} ${many}`);

export const label = (map, key) => map[key] ?? key ?? '';

/**
 * Wraps a run of digits and punctuation so it keeps its own direction inside
 * Hebrew text.
 *
 * Without this the browser reorders it by the bidi algorithm and an age range
 * of 28-38 is displayed as 38-28, which is not a formatting quibble - it is
 * the wrong number. U+2066 opens a left-to-right isolate and U+2069 closes it.
 */
export const ltr = (text) => (text === null || text === undefined || text === ''
  ? ''
  : `\u2066${text}\u2069`);

/** An age range that still reads low to high beside Hebrew. */
export const formatRange = (min, max) => {
  if (min && max) return ltr(`${min}-${max}`);
  if (min) return ltr(`${min}+`);
  if (max) return `עד ${ltr(max)}`;
  return '';
};

export const formatDateTime = (value) =>
  (value
    ? ltr(new Date(value).toLocaleString('he-IL', { dateStyle: 'short', timeStyle: 'short' }))
    : '');

export const formatDate = (value) =>
  (value ? ltr(new Date(value).toLocaleDateString('he-IL', { dateStyle: 'short' })) : '');

export const INTAKE_STATUS = {
  NEEDS_REVIEW: 'ממתין לבדיקה',
  CREATED: 'נוצר משתתף',
  MATCHED: 'עודכן משתתף קיים',
  DISMISSED: 'נדחה',
};

export const INTAKE_SOURCE = {
  META_LEAD_ADS: 'מודעת לידים',
  GOOGLE_FORM: 'טופס גוגל',
  WHATSAPP: 'וואטסאפ',
  REFERRAL: 'הפניה',
  MANUAL: 'הזנה ידנית',
};
