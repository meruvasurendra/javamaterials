const homeSearch = document.querySelector('#search');
if (homeSearch) {
    const index = document.querySelector('#lesson-index');
    const entries = [...index.querySelectorAll('li')];
    document.querySelector('#search-box').hidden = false;
    const updateResults = () => {
        const terms = homeSearch.value.trim().toLowerCase().split(/\s+/).filter(Boolean);
        let matches = 0;
        for (const entry of entries) {
            const text = entry.textContent.toLowerCase();
            entry.hidden = !terms.every(term => text.includes(term));
            if (!entry.hidden) matches++;
        }
        index.hidden = terms.length === 0;
        document.querySelector('#search-status').textContent = matches
            ? matches + (matches === 1 ? ' matching lesson' : ' matching lessons')
            : 'No matching lessons.';
    };
    homeSearch.addEventListener('input', updateResults);
    updateResults();
    const followOldLink = () => {
        if (!location.hash || location.hash === '#lessons') return;
        const link = [...index.querySelectorAll('[data-old-link]')]
            .find(element => element.dataset.oldLink === location.hash.slice(1));
        if (link) location.replace(link.href);
    };
    followOldLink();
    window.addEventListener('hashchange', followOldLink);
}

const topics = document.querySelector('.sidebar');
if (topics) {
    const links = [...topics.querySelectorAll('a[href^="#"]')];
    const updateActiveTopic = () => {
        const active = links.find(link => link.hash === location.hash) || links[0];
        for (const link of links) {
            if (link === active) link.setAttribute('aria-current', 'location');
            else link.removeAttribute('aria-current');
        }
    };
    updateActiveTopic();
    window.addEventListener('hashchange', updateActiveTopic);
    const list = topics.querySelector('ul');
    const narrowScreen = window.matchMedia('(max-width: 760px)');
    const toggle = document.createElement('button');
    toggle.type = 'button';
    toggle.className = 'topics-toggle';
    toggle.textContent = 'Course topics';
    list.id ||= 'course-topic-list';
    toggle.setAttribute('aria-controls', list.id);
    toggle.setAttribute('aria-expanded', 'false');
    list.before(toggle);
    topics.classList.add('sidebar-collapsible');

    const closeTopics = () => toggle.setAttribute('aria-expanded', 'false');
    toggle.addEventListener('click', () => {
        const expanded = toggle.getAttribute('aria-expanded') === 'true';
        toggle.setAttribute('aria-expanded', String(!expanded));
    });
    narrowScreen.addEventListener('change', closeTopics);
    topics.addEventListener('keydown', event => {
        if (event.key === 'Escape' && narrowScreen.matches &&
            toggle.getAttribute('aria-expanded') === 'true') {
            closeTopics();
            toggle.focus();
        }
    });
    for (const link of links) {
        link.addEventListener('click', event => {
            if (!narrowScreen.matches || event.ctrlKey || event.metaKey ||
                event.shiftKey || event.altKey) return;
            closeTopics();
            const target = document.getElementById(link.hash.slice(1));
            if (target) {
                if (!target.hasAttribute('tabindex')) target.tabIndex = -1;
                target.focus({ preventScroll: true });
            }
        });
    }

}

const problemSearch = document.querySelector('#problem-search');
if (problemSearch) {
    const groups = [...document.querySelectorAll('[data-group]')].map(element => ({
        element,
        lessons: [...element.querySelectorAll('[data-problem]')].map(lesson => ({
            lesson,
            text: (element.querySelector('h3').textContent + ' ' + lesson.textContent).toLowerCase()
        }))
    }));
    document.querySelector('#search-tools').hidden = false;
    problemSearch.addEventListener('input', () => {
        const terms = problemSearch.value.toLowerCase().trim().split(/\s+/).filter(Boolean);
        let count = 0;
        for (const {element, lessons} of groups) {
            let visible = 0;
            for (const {lesson, text} of lessons) {
                lesson.hidden = !terms.every(term => text.includes(term));
                if (!lesson.hidden) visible++;
            }
            element.hidden = visible === 0;
            count += visible;
        }
        document.querySelector('#problem-count').textContent = count + ' of 100 problems';
    });
    for (const link of document.querySelectorAll('a[href^="#set-"]')) {
        link.addEventListener('click', () => {
            if (problemSearch.value) {
                problemSearch.value = '';
                problemSearch.dispatchEvent(new Event('input'));
            }
        });
    }
}

if (navigator.clipboard) {
    for (const button of document.querySelectorAll('.copy')) {
        button.hidden = false;
        button.addEventListener('click', async () => {
            try {
                await navigator.clipboard.writeText(button.closest('.example').querySelector('code').textContent);
                button.textContent = 'Copied';
            } catch {
                button.textContent = 'Select code to copy';
            }
            setTimeout(() => { button.textContent = 'Copy code'; }, 1800);
        });
    }
}

if (!document.querySelector('footer .site-info-links')) {
    const footer = document.querySelector('footer') || document.body.appendChild(document.createElement('footer'));
    const container = document.createElement('div');
    container.className = 'frame';
    container.innerHTML = '<nav class="site-info-links" aria-label="Site information"><a href="/about/">About</a><a href="/contact/">Contact</a><a href="/privacy/">Privacy Policy</a><a href="/terms/">Terms of Service</a></nav>';
    footer.appendChild(container);
}
