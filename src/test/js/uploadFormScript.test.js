import assert from 'node:assert/strict';
import { beforeEach, describe, test } from 'node:test';
import jsdom from 'global-jsdom';
import {createUploadFormSubmitHandler} from '#main-javascript/uploadFormScript.js';
import fileUploadConstants from '#main-javascript/fileUploadConstants.json' with {type: "json"};

jsdom('');

function renderUploadForm() {
    document.body.innerHTML = `
<input type="hidden" name="_csrf" value="page-csrf-token">
<form id="upload-form" method="post" enctype="multipart/form-data" action="https://bucket.example/">
    <input type="hidden" name="success_action_redirect" value="https://service.example/upload?journeyId=1">
    <input type="file" name="file">
    <button type="submit">Upload and continue</button>
    <p role="status" data-uploading-text="Uploading your file"></p>
</form>`;
    return document.querySelector('form#upload-form');
}

function submit(form, file) {
    form.addEventListener('submit', createUploadFormSubmitHandler(form, () => file));
    const event = new window.Event('submit', {bubbles: true, cancelable: true});
    form.dispatchEvent(event);
    return event;
}

describe('Upload form submit handler', () => {
    let submittedForms;

    beforeEach(() => {
        submittedForms = [];
        window.HTMLFormElement.prototype.submit = function () { submittedForms.push(this); };
    });

    test('Posts the details of a file over the size limit to the success redirect URL instead of uploading it', () => {
        const form = renderUploadForm();
        const file = {name: 'cert.pdf', type: 'application/pdf', size: fileUploadConstants.maxFileSizeBytes + 1};

        const event = submit(form, file);

        assert.ok(event.defaultPrevented);
        assert.equal(submittedForms.length, 1);
        assert.equal(submittedForms[0].action, 'https://service.example/upload?journeyId=1');
        assert.deepEqual(
            Object.fromEntries(new window.FormData(submittedForms[0])),
            {_csrf: 'page-csrf-token', name: 'cert.pdf', contentType: 'application/pdf', contentLength: `${file.size}`},
        );
    });

    test('Shows the uploading status and disables the button while a file within the size limit uploads', () => {
        const form = renderUploadForm();
        const file = {name: 'cert.pdf', type: 'application/pdf', size: fileUploadConstants.maxFileSizeBytes};

        const event = submit(form, file);

        assert.ok(!event.defaultPrevented);
        assert.equal(form.querySelector('[role="status"]').textContent, 'Uploading your file');
        assert.ok(form.querySelector('button[type="submit"]').disabled);
    });

    test('Leaves the form alone when no file is selected', () => {
        const form = renderUploadForm();

        const event = submit(form, undefined);

        assert.ok(!event.defaultPrevented);
        assert.equal(form.querySelector('[role="status"]').textContent, '');
        assert.ok(!form.querySelector('button[type="submit"]').disabled);
    });
});
