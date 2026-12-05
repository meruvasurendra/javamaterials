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
