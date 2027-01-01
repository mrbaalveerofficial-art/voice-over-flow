const wave = document.querySelector('.wave');
for (let i = 0; i < 42; i++) {
  const bar = document.createElement('i');
  bar.style.height = (10 + 86 * Math.abs(Math.sin(i * .27) * Math.cos(i * 1.2))) + '%';
  bar.style.animationDelay = -i * .08 + 's';
  wave.append(bar);
}
const toggle = document.querySelector('#language');
const labels = [...document.querySelectorAll('[data-hi]')];
for (const label of labels) label.dataset.en = label.textContent;
function setLanguage(lang) {
  document.documentElement.lang = lang;
  for (const label of labels) label.textContent = label.dataset[lang];
  toggle.lang = lang === 'hi' ? 'en' : 'hi';
  toggle.textContent = toggle.lang === 'hi' ? 'हिन्दी' : 'English';
}
toggle.addEventListener('click', () => setLanguage(toggle.lang));
if (navigator.language.startsWith('hi')) setLanguage('hi');
