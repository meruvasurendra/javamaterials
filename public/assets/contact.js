// Set this to the public form ID from the site's verified Formspree project.
const contactFormId = '';
if (/^[a-zA-Z0-9]+$/.test(contactFormId)) {
    const form = document.getElementById('contact-form');
    form.action = 'https://formspree.io/f/' + contactFormId;
    document.getElementById('private-contact').hidden = false;
}
