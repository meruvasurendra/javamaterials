const studyChecks = [...document.querySelectorAll('[data-study-check]')];
const studyProgress = document.querySelector('#core-progress');

function updateStudyProgress() {
    const done = studyChecks.filter(check => check.checked).length;
    studyProgress.textContent = done + ' of ' + studyChecks.length + ' study topics checked';
}

for (const check of studyChecks) {
    const key = 'java-materials:core-study:' + check.id;
    try {
        check.checked = localStorage.getItem(key) === 'done';
    } catch {
        // The checklist still works when storage is unavailable.
    }
    check.addEventListener('change', () => {
        try {
            if (check.checked) localStorage.setItem(key, 'done');
            else localStorage.removeItem(key);
        } catch {
            // The current page still tracks selection.
        }
        updateStudyProgress();
    });
}
updateStudyProgress();

function revealSavedLesson() {
    const id = location.hash.slice(1);
    const lesson = document.getElementById(id);
    const archive = lesson?.closest('#core-reference');
    if (archive && !archive.open) {
        archive.open = true;
        lesson.scrollIntoView();
    }
}
window.addEventListener('hashchange', revealSavedLesson);
revealSavedLesson();
