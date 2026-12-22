import fileUploadConstants from './fileUploadConstants.json' with {type: "json"};

export function addUploadFormListener() {
    const form = document.querySelector('form#upload-form');
    if (form)
        form.addEventListener('submit', createUploadFormSubmitHandler(form));
}

export function createUploadFormSubmitHandler(form, getFile = getSelectedFile) {
    return (event) => {
        const file = getFile(form);
        if (!file)
            return;

        if (file.size > fileUploadConstants.maxFileSizeBytes) {
            // S3 would reject the file with its own error page, so post its details to the step to show ours instead
            event.preventDefault();
            submitFileDetails(form, file);
        } else {
            showUploading(form);
        }
    }
}

function submitFileDetails(form, file) {
    const detailsForm = document.createElement('form');
    // S3 redirects back to this URL, which leaves out S3's parameters so an earlier upload isn't completed again
    detailsForm.action = form.querySelector('input[name="success_action_redirect"]').value;
    detailsForm.method = 'POST';
    detailsForm.hidden = true;

    const fields = {
        _csrf: document.querySelector('input[name="_csrf"]').value,
        name: file.name,
        contentType: file.type,
        contentLength: file.size,
    };
    for (const [name, value] of Object.entries(fields)) {
        const input = document.createElement('input');
        input.type = 'hidden';
        input.name = name;
        input.value = value;
        detailsForm.appendChild(input);
    }

    document.body.appendChild(detailsForm);
    detailsForm.submit();
}

function showUploading(form) {
    form.querySelector('button[type="submit"]').disabled = true;
    const status = form.querySelector('[role="status"]');
    status.textContent = status.dataset.uploadingText;
}

function getSelectedFile(form) {
    return form.querySelector('input[type="file"]').files[0];
}
