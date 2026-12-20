// Photo preview for the registration form (/register).
// auth.js handles only password-toggle and must not know about this page's
// photo widget: it is also loaded by login.jsp, which has no photo input.
(function () {
    'use strict';

    document.addEventListener('DOMContentLoaded', function () {
        var photoInput = document.getElementById('reg-photo-input');
        if (!photoInput) {
            return;
        }
        var photoImg = document.getElementById('reg-photo-preview-img');
        var photoPlaceholder = document.querySelector('#reg-photo-preview .paw-photo-placeholder');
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
            // Early size warning; server validates format and size too.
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
})();
