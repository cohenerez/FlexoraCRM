/**
 * Sends each Google Form response straight into FlexoraCRM.
 *
 * Paste this into the form's own Apps Script (Extensions > Apps Script), set
 * the two script properties below, then add an installable trigger:
 *   Triggers > Add Trigger > onFormSubmit > From form > On form submit
 *
 * No Google API scope is involved and nothing has to be granted to FlexoraCRM:
 * the script runs as Efrat, inside her own form.
 *
 * Script properties (Project Settings > Script properties):
 *   INTAKE_URL     https://her-domain/api/webhooks/form
 *   INTAKE_SECRET  the same string as INTAKE_FORM_SECRET on the server
 *
 * The question titles below are matched loosely, so "טלפון נייד" and "טלפון"
 * both land in the phone field. Edit FIELDS to match the real form.
 */

var FIELDS = {
  firstName: ['שם פרטי', 'first name'],
  lastName: ['שם משפחה', 'last name'],
  phone: ['טלפון', 'נייד', 'phone'],
  email: ['מייל', 'אימייל', 'email', 'דוא'],
  gender: ['מגדר', 'gender'],
  city: ['עיר', 'יישוב', 'city'],
  birthDate: ['תאריך לידה', 'birth'],
  marketingConsent: ['דיוור', 'הסכמה', 'consent']
};

function onFormSubmit(e) {
  var props = PropertiesService.getScriptProperties();
  var url = props.getProperty('INTAKE_URL');
  var secret = props.getProperty('INTAKE_SECRET');
  if (!url || !secret) {
    throw new Error('INTAKE_URL and INTAKE_SECRET must be set in script properties');
  }

  var payload = { responseId: e.response.getId() };
  var answers = e.response.getItemResponses();

  for (var i = 0; i < answers.length; i++) {
    var title = String(answers[i].getItem().getTitle()).toLowerCase();
    var value = answers[i].getResponse();
    if (Array.isArray(value)) { value = value.join(', '); }

    for (var key in FIELDS) {
      if (payload[key] !== undefined) { continue; }
      var words = FIELDS[key];
      for (var w = 0; w < words.length; w++) {
        if (title.indexOf(String(words[w]).toLowerCase()) !== -1) {
          payload[key] = value;
          break;
        }
      }
    }
  }

  // A consent question answers in words; the server wants a yes or a no.
  if (payload.marketingConsent !== undefined) {
    var answer = String(payload.marketingConsent).trim().toLowerCase();
    payload.marketingConsent =
      answer === 'כן' || answer === 'yes' || answer === 'true' || answer === 'מאשר' ||
      answer === 'מאשרת' || answer.indexOf('מסכים') === 0 || answer.indexOf('מסכימה') === 0;
  }

  var response = UrlFetchApp.fetch(url, {
    method: 'post',
    contentType: 'application/json',
    headers: { 'X-Intake-Secret': secret },
    payload: JSON.stringify(payload),
    muteHttpExceptions: true
  });

  var code = response.getResponseCode();
  if (code < 200 || code >= 300) {
    // Throwing makes the failure show up in the Apps Script executions log and
    // in the owner's failure email, instead of a response disappearing quietly.
    throw new Error('FlexoraCRM answered ' + code + ': ' + response.getContentText());
  }
}
