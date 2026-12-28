import {initAll as initGDS} from 'govuk-frontend';
import {initSelectAutocomplete} from "./autocomplete";
// TODO PDJB-2537: Remove the file upload listener when the PRESIGNED_POST_UPLOADS flag is removed
import {addFileUploadListener} from "./fileUploadScript";
import {addUploadFormListener} from "./uploadFormScript";
import $ from 'jquery'
import {initAll as initMoJDS} from '@ministryofjustice/frontend'
import {initFilterToggleButton} from "./filterToggleButton"
import {initPlausibleEventButtons} from "./plausibleTransactionEvent"
import {initPaymentStatusPoller} from "./paymentStatusPoller"
import '../resources/css/custom.scss'

initGDS()

initSelectAutocomplete()

addFileUploadListener()

addUploadFormListener()

window.$ = $
initMoJDS()
initFilterToggleButton()
initPlausibleEventButtons()
initPaymentStatusPoller()
