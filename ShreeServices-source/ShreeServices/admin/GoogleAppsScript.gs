// Deploy as a Web App. Protect the endpoint with a server-side authentication layer
// before production; a public Apps Script URL is not a secure authorization boundary.
const ADMIN_EMAIL = 'sscmaza@gmail.com';
const SHEET_ID = 'REPLACE_WITH_SHEET_ID';
function doPost(e) {
  try {
    const x = JSON.parse(e.postData.contents);
    const fields = ['name','mobile','city','state','dob','deviceCode','timestamp'];
    if (fields.some(k => typeof x[k] !== 'string' || x[k].length > 300)) throw Error('Invalid input');
    const safe = fields.map(k => /^[=+@\-]/.test(x[k]) ? "'" + x[k] : x[k]);
    SpreadsheetApp.openById(SHEET_ID).getSheets()[0].appendRow(safe);
    MailApp.sendEmail(ADMIN_EMAIL, 'Shree Services registration', 'New registration: ' + x.deviceCode);
    return ContentService.createTextOutput(JSON.stringify({ok:true})).setMimeType(ContentService.MimeType.JSON);
  } catch(err) { return ContentService.createTextOutput(JSON.stringify({ok:false})).setMimeType(ContentService.MimeType.JSON); }
}
