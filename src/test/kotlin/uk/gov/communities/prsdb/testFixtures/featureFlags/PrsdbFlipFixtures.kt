package uk.gov.communities.prsdb.testFixtures.featureFlags

import org.springframework.stereotype.Service
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbFlip

// Outside uk.gov.communities.prsdb.webapp so Spring's component scan doesn't create these beans in tests
@PrsdbFlip(name = "prsdb-flip-fixture", alterBean = "prsdb-flip-fixture-flag-on")
interface PrsdbFlipFixture

@Service("prsdb-flip-fixture-flag-off")
class PrsdbFlipFixtureImplFlagOff : PrsdbFlipFixture

@Service("prsdb-flip-fixture-flag-on")
class PrsdbFlipFixtureImplFlagOn : PrsdbFlipFixture

interface PrsdbFlipMethodFixture {
    @PrsdbFlip(name = "prsdb-flip-method-fixture", alterBean = "prsdb-flip-method-fixture-flag-on")
    fun flippedMethod()
}

@Service("prsdb-flip-method-fixture-flag-off")
class PrsdbFlipMethodFixtureImplFlagOff : PrsdbFlipMethodFixture {
    override fun flippedMethod() {}
}

@Service("prsdb-flip-method-fixture-flag-on")
class PrsdbFlipMethodFixtureImplFlagOn : PrsdbFlipMethodFixture {
    override fun flippedMethod() {}
}
