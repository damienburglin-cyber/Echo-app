/* Echo app 0.8: fills GlobalExam's sign-in form with the email and password saved in the app, then sends it.
   Run by the app itself (never by the Echo page), and only on a https://*.global-exam.com page.
   Returns what it did: "submitted", "email_only" (the form asks for the password on a next step),
   "no_form" (no sign-in form on this page). Password fields are emptied a few seconds later. */
window.__echoLogin = (email, password) => {
  const shown = el => { const r = el.getBoundingClientRect(); const s = getComputedStyle(el); return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none'; };
  const inputs = [...document.querySelectorAll('input')].filter(shown);
  const pass = inputs.find(i => i.type === 'password');
  const mail = inputs.find(i => i.type === 'email' || /e-?mail|user(name)?|login|identifiant/i.test((i.name || '') + ' ' + (i.id || '') + ' ' + (i.autocomplete || '') + ' ' + (i.placeholder || '')));
  if (!pass && !mail) return 'no_form';
  /* React and similar pages listen to the native setter and to input events, not to .value alone */
  const set = (el, v) => { const d = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value'); d.set.call(el, v); el.dispatchEvent(new Event('input', { bubbles: true })); el.dispatchEvent(new Event('change', { bubbles: true })); };
  if (mail && mail.value !== email) set(mail, email);
  if (pass) set(pass, password);
  const form = (pass || mail).form;
  const label = b => ((b.innerText || b.value || b.getAttribute('aria-label') || '') + '').trim();
  const scope = form || document;
  const btn = [...scope.querySelectorAll('button, input[type=submit]')].filter(shown)
    .find(b => b.type === 'submit' || /^(se connecter|connexion|me connecter|log ?in|sign ?in|continuer|continue|suivant|next|valider)$/i.test(label(b)));
  setTimeout(() => { if (btn) btn.click(); else if (form && form.requestSubmit) form.requestSubmit(); else if (form) form.submit(); }, 300);
  setTimeout(() => { document.querySelectorAll('input[type=password]').forEach(i => { try { set(i, ''); } catch (e) { i.value = ''; } }); }, 6000);
  return pass ? 'submitted' : 'email_only';
};
