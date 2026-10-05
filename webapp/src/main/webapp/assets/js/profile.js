(function () {
    'use strict';

    // Tab click-to-switch behaviour lives in assets/js/tabs.js, shared with
    // tutor-edit.jsp: both pages load it alongside this script.

    // ---- photo (in-memory preview, same approach as tutor-new.js) --------
    document.addEventListener('DOMContentLoaded', function () {
        var photoInput = document.getElementById('profile-photo-input');
        if (!photoInput) {
            return;
        }
        var photoImg = document.getElementById('profile-photo-preview-img');
        var photoPlaceholder = document.querySelector('#profile-photo-preview .paw-photo-placeholder');
        var chooseButton = document.querySelector('.paw-photo-upload-actions .paw-btn');
        var maxPhotoBytes = Number(photoInput.dataset.maxBytes) || 0;

        chooseButton.addEventListener('click', function () {
            photoInput.click();
        });
        photoInput.addEventListener('change', function () {
            var file = photoInput.files[0];
            if (!file) {
                return;
            }
            // Early warning; the server validates size and format anyway.
            if (maxPhotoBytes && file.size > maxPhotoBytes) {
                window.alert(photoInput.dataset.oversizeMessage);
                photoInput.value = '';
                return;
            }
            var reader = new FileReader();
            reader.onload = function () {
                photoImg.src = reader.result;
                photoImg.hidden = false;
                photoPlaceholder.hidden = true;
            };
            reader.readAsDataURL(file);
        });
    });

    // ---- languages I am learning ----------------------------------------
    // Same chips/rows as tutor-new.js, but a single level per language
    // (not a range) and a free-text goal per row.
    document.addEventListener('DOMContentLoaded', function () {
        var rowsContainer = document.getElementById('profile-lang-rows');
        var dynamicFields = document.getElementById('profile-lang-dynamic-fields');
        var form = document.getElementById('profile-account-form');
        if (!rowsContainer || !dynamicFields || !form) {
            return;
        }

        // language code -> chosen level (string), or null if active with no level yet.
        var selectedLangs = {};

        document.querySelectorAll('.paw-lang-toggle[data-flag]').forEach(function (btn) {
            btn.querySelector('.paw-lang-flag').style.backgroundImage =
                    "url('https://flagcdn.com/w40/" + btn.dataset.flag + ".png')";
        });

        function goalInputFor(code) {
            return rowsContainer.querySelector('[data-goal-input][data-lang="' + code + '"]');
        }

        function paintLevelRow(code) {
            var level = selectedLangs[code];
            document.querySelectorAll('.paw-level-toggle[data-lang="' + code + '"]').forEach(function (b) {
                var on = b.dataset.level === level;
                b.classList.toggle('paw-level-toggle-active', on);
                b.setAttribute('aria-pressed', String(on));
            });
        }

        function setLanguageActive(code, active) {
            var btn = document.querySelector('.paw-lang-toggle[data-lang="' + code + '"]');
            var row = document.querySelector('.paw-lang-row[data-lang-row="' + code + '"]');
            if (!btn || !row) {
                return;
            }
            btn.classList.toggle('paw-lang-toggle-active', active);
            btn.setAttribute('aria-pressed', String(active));
            row.hidden = !active;
            if (active) {
                if (!(code in selectedLangs)) {
                    selectedLangs[code] = null;
                }
                paintLevelRow(code);
            } else {
                delete selectedLangs[code];
                var goalInput = goalInputFor(code);
                if (goalInput) {
                    goalInput.value = '';
                }
                paintLevelRow(code);
            }
        }

        document.querySelectorAll('.paw-lang-toggle').forEach(function (btn) {
            btn.setAttribute('aria-pressed', 'false');
            btn.addEventListener('click', function () {
                setLanguageActive(btn.dataset.lang, !btn.classList.contains('paw-lang-toggle-active'));
            });
        });

        // One click picks the level; another click on the same one unselects it.
        document.querySelectorAll('.paw-level-toggle').forEach(function (btn) {
            btn.setAttribute('aria-pressed', 'false');
            btn.addEventListener('click', function () {
                var code = btn.dataset.lang, level = btn.dataset.level;
                selectedLangs[code] = selectedLangs[code] === level ? null : level;
                paintLevelRow(code);
            });
        });

        /** Rebuilds the state from what the server re-rendered after an error. */
        function rehydrate() {
            var byIndex = {};
            dynamicFields.querySelectorAll('input[name^="languages["]').forEach(function (input) {
                var parts = input.name.match(/^languages\[(\d+)\]\.(\w+)$/);
                if (!parts) {
                    return;
                }
                byIndex[parts[1]] = byIndex[parts[1]] || {};
                byIndex[parts[1]][parts[2]] = input.value;
            });
            Object.keys(byIndex).forEach(function (index) {
                var entry = byIndex[index];
                if (!entry.language) {
                    return;
                }
                setLanguageActive(entry.language, true);
                selectedLangs[entry.language] = entry.level || null;
                paintLevelRow(entry.language);
                var goalInput = goalInputFor(entry.language);
                if (goalInput) {
                    goalInput.value = entry.goal || '';
                }
            });
        }

        function hiddenInput(name, value) {
            var input = document.createElement('input');
            input.type = 'hidden';
            input.name = name;
            input.value = value;
            return input;
        }

        form.addEventListener('submit', function () {
            dynamicFields.innerHTML = '';
            var index = 0;
            Object.keys(selectedLangs).forEach(function (code) {
                var goalInput = goalInputFor(code);
                dynamicFields.appendChild(hiddenInput('languages[' + index + '].language', code));
                dynamicFields.appendChild(hiddenInput('languages[' + index + '].level', selectedLangs[code] || ''));
                dynamicFields.appendChild(hiddenInput('languages[' + index + '].goal', goalInput ? goalInput.value : ''));
                index++;
            });
        });

        rehydrate();
    });
})();
