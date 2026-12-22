package uk.gov.communities.prsdb.webapp.exceptions

import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType

class UnexpectedElectricalCertTypeException(
    certType: CertificateType?,
) : PrsdbWebException("Electrical cert type must be EIC or EICR but was $certType")
