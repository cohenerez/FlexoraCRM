// src/whatsapp.js
//
// Opening WhatsApp with the message already written, rather than sending it.
//
// Sending programmatically means Meta's Business Platform: a verified business,
// a phone number that can no longer be used in the normal app, templates
// approved in advance, and a per-message charge. For one matchmaker that is
// the wrong shape, and the unofficial libraries that avoid it risk getting her
// number banned.
//
// A wa.me link costs nothing, needs no approval, and sends from her own number
// - which matters here. A match suggestion arriving from an anonymous business
// line reads very differently from one arriving from Efrat.

/**
 * Israeli numbers as people actually type them, turned into the international
 * form wa.me needs. Returns null when there is nothing usable, so callers can
 * hide the button instead of opening a broken link.
 */
export function toInternational(phone) {
  if (!phone) return null;

  const digits = String(phone).replace(/\D/g, '');
  if (!digits) return null;

  if (digits.startsWith('972')) {
    return digits.length >= 11 ? digits : null;
  }
  if (digits.startsWith('00972')) {
    return digits.slice(2);
  }
  // 0501234567 -> 972501234567
  if (digits.startsWith('0')) {
    const rest = digits.slice(1);
    return rest.length === 9 ? `972${rest}` : null;
  }
  // 501234567, typed without the leading zero
  if (digits.length === 9 && digits.startsWith('5')) {
    return `972${digits}`;
  }
  return null;
}

/** The wa.me URL, or null when the number cannot be dialled. */
export function waLink(phone, text) {
  const number = toInternational(phone);
  if (!number) return null;
  const query = text ? `?text=${encodeURIComponent(text)}` : '';
  return `https://wa.me/${number}${query}`;
}

export function openWhatsApp(phone, text) {
  const url = waLink(phone, text);
  if (url) window.open(url, '_blank', 'noopener');
}

/**
 * Default wording. WhatsApp shows the text in the compose box before anything
 * is sent, so Efrat reads and edits every message - these only save typing.
 */
export const messages = {
  invite: (name, eventTitle, when, place) => {
    const where = place ? ` ב${place}` : '';
    return `היי ${name}, מה שלומך?\n`
      + `יש לי מפגש בתאריך ${when}${where} שאני חושבת שיתאים לך.\n`
      + `מעוניין/ת שאשמור מקום?`;
  },

  introduce: (toName, otherName, otherPhone, note) => {
    const extra = note ? `\n${note}` : '';
    return `היי ${toName},\n`
      + `רציתי להציע לך היכרות עם ${otherName}.\n`
      + `הטלפון: ${otherPhone || 'אעביר בהמשך'}${extra}\n`
      + `אין שום לחץ - תראה/י אם זה מתאים לך.`;
  },

  followUp: (name) => `היי ${name}, רק רציתי לשמוע איך היה.`,
};
