/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.vo.contact.frontend.controllers

import play.api.i18n.{Lang, Messages}
import play.api.libs.json.{JsString, Json}
import play.api.mvc.Call
import play.api.test.Helpers.*
import uk.gov.hmrc.vo.contact.frontend.connectors.FakeDataCacheConnector
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.{DataRequiredActionImpl, DataRetrievalAction, FakeDataRetrievalAction}
import uk.gov.hmrc.vo.contact.frontend.identifiers.*
import uk.gov.hmrc.vo.contact.frontend.journey.model.TellUsMorePage
import uk.gov.hmrc.vo.contact.frontend.models.*
import uk.gov.hmrc.vo.contact.frontend.utils.{CheckYourAnswersHelper, MessageControllerComponentsHelpers, UserAnswers}
import uk.gov.hmrc.vo.contact.frontend.viewmodels.AnswerSection
import uk.gov.hmrc.vo.contact.frontend.views.html.error.internal_server_error
import uk.gov.hmrc.vo.contact.frontend.views.html.{check_your_answers, error}
import uk.gov.hmrc.vo.service.connectors.AuditService

import java.time.LocalDate
import java.util.Locale

class CheckYourAnswersControllerSpec extends ControllerSpecBase:

  val mockUserAnswers: UserAnswers = mock[UserAnswers]

  implicit val messagesEnglish: Messages = messagesApi.preferred(Seq(Lang(Locale.UK)))

  def checkYourAnswers: check_your_answers             = inject[check_your_answers]
  def internalServerError: error.internal_server_error = inject[internal_server_error]

  def onwardRoute: Call          = routes.EnquiryCategoryController.onPageLoad(NormalMode)
  def auditService: AuditService = inject[AuditService]

  def controller(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap) =
    CheckYourAnswersController(
      auditService,
      messagesApi,
      FakeDataCacheConnector,
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      checkYourAnswers,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  private def answers(
    contactReason: Option[String] = None,
    enquiryCategory: Option[String] = None,
    councilTaxSubcategory: Option[String] = None,
    businessRatesSubcategory: Option[String] = None,
    fairRentEnquiry: Option[String] = None
  ): UserAnswers =
    val values = Seq(
      ContactReasonId.toString            -> contactReason,
      EnquiryCategoryId.toString          -> enquiryCategory,
      CouncilTaxSubcategoryId.toString    -> councilTaxSubcategory,
      BusinessRatesSubcategoryId.toString -> businessRatesSubcategory,
      FairRentEnquiryId.toString          -> fairRentEnquiry
    ).flatMap { case (key, value) => value.map(key -> JsString(_)) }.toMap

    UserAnswers(CacheMap(cacheMapId, values))

  "Check Your Answers Controller" should {

    "provide its configured execution context" in {
      controller().given_ExecutionContext should not be null
    }

    "navigate to the confirmation email page" in {
      val result = controller().goToConfirmationPage()(getRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.ConfirmationController.onPageLoadSendEmail().url)
    }

    "fail when no enquiry has been selected" in {
      val answers = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, Map(ContactReasonId.toString -> JsString("new_enquiry")))))
      val result  = controller(answers).onPageLoad()(getRequest)

      intercept[Exception](status(result))
    }

    "build an answer section for each fair rent enquiry" in
      Seq("submit_new_application", "check_fair_rent_register", "other_request").foreach { enquiry =>
        controller().userAnswersSectionBuilder(answers(enquiryCategory = Some("fair_rent"), fairRentEnquiry = Some(enquiry))).isDefined shouldBe true
      }

    "select back links for existing and fair rent enquiries" in {
      val addressRoute = routes.PropertyAddressController.onPageLoad(NormalMode).url

      controller().enquiryBackLink(answers(contactReason = Some("new_enquiry"), fairRentEnquiry = Some("submit_new_application")))        shouldBe addressRoute
      controller().enquiryBackLink(answers(contactReason = Some("new_enquiry"), fairRentEnquiry = Some("check_fair_rent_register")))      shouldBe addressRoute
      controller().enquiryBackLink(answers(contactReason = Some("new_enquiry"), fairRentEnquiry = Some("other_request")))                 shouldBe addressRoute
      controller().enquiryBackLink(answers(contactReason = Some("new_enquiry"), businessRatesSubcategory = Some("business_rates_other"))) shouldBe addressRoute
      controller().enquiryBackLink(answers(contactReason = Some("more_details")))                                                         shouldBe routes.WhatElseController.onPageLoad.url
      controller().enquiryBackLink(answers(contactReason = Some("update_existing")))                                                      shouldBe routes.AnythingElseTellUsController.onPageLoad.url
    }

    "return 200 for a GET" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_property_demolished"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is blank" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = ""
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is council_tax_business_uses" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_business_uses"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is council_tax_area_change" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_area_change"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is council_tax_other" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_other"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is council_tax_annexe" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_annexe"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is council_tax_band_too_high" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_band_too_high"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is council_tax_bill" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_bill"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is council_tax_band_for_new" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_band_for_new"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is council_tax_property_empty" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_property_empty"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is council_tax_property_poor_repair" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_property_poor_repair"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is council_tax_property_split_merge" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_property_split_merge"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString         -> JsString(contactReason),
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is business_rates_from_home" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "business_rates"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "business_rates_from_home"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString            -> JsString(contactReason),
        EnquiryCategoryId.toString          -> JsString(ec),
        BusinessRatesSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString           -> Json.toJson(contactDetails),
        PropertyAddressId.toString          -> Json.toJson(propertyAddress),
        TellUsMoreId.toString               -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is business_rates_bill" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "business_rates"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "business_rates_bill"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString            -> JsString(contactReason),
        EnquiryCategoryId.toString          -> JsString(ec),
        BusinessRatesSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString           -> Json.toJson(contactDetails),
        PropertyAddressId.toString          -> Json.toJson(propertyAddress),
        TellUsMoreId.toString               -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is business_rates_property_empty" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "business_rates"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "business_rates_property_empty"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString            -> JsString(contactReason),
        EnquiryCategoryId.toString          -> JsString(ec),
        BusinessRatesSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString           -> Json.toJson(contactDetails),
        PropertyAddressId.toString          -> Json.toJson(propertyAddress),
        TellUsMoreId.toString               -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is business_rates_changes" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "business_rates"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "business_rates_changes"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString            -> JsString(contactReason),
        EnquiryCategoryId.toString          -> JsString(ec),
        BusinessRatesSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString           -> Json.toJson(contactDetails),
        PropertyAddressId.toString          -> Json.toJson(propertyAddress),
        TellUsMoreId.toString               -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is business_rates_change_valuation" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "business_rates"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "business_rates_change_valuation"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString            -> JsString(contactReason),
        EnquiryCategoryId.toString          -> JsString(ec),
        BusinessRatesSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString           -> Json.toJson(contactDetails),
        PropertyAddressId.toString          -> Json.toJson(propertyAddress),
        TellUsMoreId.toString               -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is business_rates_valuation" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "business_rates"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "business_rates_valuation"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString            -> JsString(contactReason),
        EnquiryCategoryId.toString          -> JsString(ec),
        BusinessRatesSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString           -> Json.toJson(contactDetails),
        PropertyAddressId.toString          -> Json.toJson(propertyAddress),
        TellUsMoreId.toString               -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is business_rates_demolished" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "business_rates"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "business_rates_demolished"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString            -> JsString(contactReason),
        EnquiryCategoryId.toString          -> JsString(ec),
        BusinessRatesSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString           -> Json.toJson(contactDetails),
        PropertyAddressId.toString          -> Json.toJson(propertyAddress),
        TellUsMoreId.toString               -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is business_rates_not_used" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "business_rates"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "business_rates_not_used"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString            -> JsString(contactReason),
        EnquiryCategoryId.toString          -> JsString(ec),
        BusinessRatesSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString           -> Json.toJson(contactDetails),
        PropertyAddressId.toString          -> Json.toJson(propertyAddress),
        TellUsMoreId.toString               -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is business_rates_self_catering" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "business_rates"
      val contactReason         = "new_enquiry"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "business_rates_self_catering"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        ContactReasonId.toString            -> JsString(contactReason),
        EnquiryCategoryId.toString          -> JsString(ec),
        BusinessRatesSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString           -> Json.toJson(contactDetails),
        PropertyAddressId.toString          -> Json.toJson(propertyAddress),
        TellUsMoreId.toString               -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK
    }

    "return 200 for a GET if subcategory is other-ha-hb-enquiry" in {
      val contactDetails            = ContactDetails("a", "c", "e")
      val ec                        = "housing_benefit"
      val contactReason             = "new_enquiry"
      val propertyAddress           = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val housingBenefitSubcategory = "other-ha-hb-enquiry"

      val validData = Map(
        ContactReasonId.toString          -> JsString(contactReason),
        EnquiryCategoryId.toString        -> JsString(ec),
        TellUsMorePage.lastTellUsMorePage -> JsString(housingBenefitSubcategory),
        ContactDetailsId.toString         -> Json.toJson(contactDetails),
        PropertyAddressId.toString        -> Json.toJson(propertyAddress),
        housingBenefitSubcategory         -> JsString("Enquiry details")
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK

      val content = contentAsString(result)
      content should include("What is your enquiry about?")
      content should include("Housing Benefit and Local Housing Allowances")
      content should include("What is your other Housing Benefit or Local Housing Allowances enquiry?")
      content should include("Enquiry details")
    }

    "use backLink to PropertyAddress for Housing Benefit category " in {
      val contactDetails            = ContactDetails("a", "c", "e")
      val ec                        = "housing_benefit"
      val contactReason             = "new_enquiry"
      val propertyAddress           = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val housingBenefitSubcategory = "other-ha-hb-enquiry"

      val validData = Map(
        ContactReasonId.toString          -> JsString(contactReason),
        EnquiryCategoryId.toString        -> JsString(ec),
        TellUsMorePage.lastTellUsMorePage -> JsString(housingBenefitSubcategory),
        ContactDetailsId.toString         -> Json.toJson(contactDetails),
        PropertyAddressId.toString        -> Json.toJson(propertyAddress),
        housingBenefitSubcategory         -> JsString("Enquiry details")
      )

      val cacheMap = CacheMap(cacheMapId, validData)

      val getRelevantData = FakeDataRetrievalAction(Some(cacheMap))

      controller(getRelevantData).enquiryBackLink(UserAnswers(cacheMap)) shouldBe routes.PropertyAddressController.onPageLoad(NormalMode).url
    }

    "redirect to Session Expired for a GET if not existing data is found" in {
      val result = controller(dontGetAnyData).onPageLoad()(getRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
    }

    "The user answers section builder produces sections for new enquiry for poor repair" in {
      when(mockUserAnswers.contactReason) `thenReturn` Some("new_enquiry")
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
      when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_property_poor_repair")
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("a"))
      when(mockUserAnswers.datePropertyChanged) `thenReturn` Some(LocalDate.of(2021, 1, 1))

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.enquiryCategory,
          checkYourAnswersHelper.councilTaxSubcategory,
          checkYourAnswersHelper.datePropertyChanged(),
          checkYourAnswersHelper.tellUsMore("tellUsMore.poorRepair.heading"),
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress
        ).flatten
      ))
    }

    "The user answers section builder produces sections for new enquiry for business rate from home" in {
      when(mockUserAnswers.contactReason) `thenReturn` Some("new_enquiry")
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
      when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_from_home")
      when(mockUserAnswers.datePropertyChanged) `thenReturn` Some(LocalDate.of(2021, 1, 1))
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("a"))

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.enquiryCategory,
          checkYourAnswersHelper.businessRatesSubcategory,
          checkYourAnswersHelper.datePropertyChanged("datePropertyChanged.business.title"),
          checkYourAnswersHelper.tellUsMore("tellUsMore.business.heading"),
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress
        ).flatten
      ))
    }

    "The user answers section builder produces sections for new enquiry for business rate not used" in {
      when(mockUserAnswers.contactReason) `thenReturn` Some("new_enquiry")
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
      when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_not_used")
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("a"))
      when(mockUserAnswers.datePropertyChanged) `thenReturn` Some(LocalDate.of(2021, 1, 1))

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.enquiryCategory,
          checkYourAnswersHelper.businessRatesSubcategory,
          checkYourAnswersHelper.datePropertyChanged("datePropertyChanged.notUsed.title"),
          checkYourAnswersHelper.tellUsMore("tellUsMore.notUsed.heading"),
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress
        ).flatten
      ))
    }

    "The user answers section builder produces sections for new enquiry for business rates other" in {
      when(mockUserAnswers.contactReason) `thenReturn` Some("new_enquiry")
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
      when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_other")
      when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("a"))
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.enquiryCategory,
          checkYourAnswersHelper.businessRatesSubcategory,
          checkYourAnswersHelper.tellUsMore("tellUsMore.business.other.heading"),
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress
        ).flatten
      ))
    }

    "The user answers section builder produces sections for new enquiry for business" in {
      when(mockUserAnswers.contactReason) `thenReturn` Some("new_enquiry")
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
      when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_business_uses")
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.councilTaxBusinessEnquiry) `thenReturn` Some("")
      when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("a"))
      when(mockUserAnswers.datePropertyChanged) `thenReturn` Some(LocalDate.of(2021, 1, 1))

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.enquiryCategory,
          checkYourAnswersHelper.councilTaxSubcategory,
          checkYourAnswersHelper.datePropertyChanged("datePropertyChanged.business.title"),
          checkYourAnswersHelper.tellUsMore("tellUsMore.business.heading"),
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress
        ).flatten
      ))
    }

    "The user answers section builder produces sections for new enquiry for change area" in {
      when(mockUserAnswers.contactReason) `thenReturn` Some("new_enquiry")
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
      when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_area_change")
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("a"))
      when(mockUserAnswers.datePropertyChanged) `thenReturn` Some(LocalDate.of(2021, 1, 1))

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.enquiryCategory,
          checkYourAnswersHelper.councilTaxSubcategory,
          checkYourAnswersHelper.datePropertyChanged("datePropertyChanged.areaChange.title"),
          checkYourAnswersHelper.tellUsMore("tellUsMore.areaChange.heading"),
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress
        ).flatten
      ))
    }

    "The user answers section builder produces sections for new enquiry for other" in {
      when(mockUserAnswers.contactReason) `thenReturn` Some("new_enquiry")
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
      when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_other")
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("a"))

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.enquiryCategory,
          checkYourAnswersHelper.councilTaxSubcategory,
          checkYourAnswersHelper.tellUsMore("tellUsMore.other.heading"),
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress
        ).flatten
      ))
    }

    "The user answers section builder produces sections for existing enquiry" in {
      when(mockUserAnswers.contactReason) `thenReturn` Some("more_details")
      when(mockUserAnswers.existingEnquiryCategory) `thenReturn` Some("council_tax")
      when(mockUserAnswers.refNumber) `thenReturn` None
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.whatElse) `thenReturn` Some("a")

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.existingEnquiryCategory,
          checkYourAnswersHelper.refNumber,
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress,
          checkYourAnswersHelper.whatElse
        ).flatten
      ))
    }

    "The user answers section builder produces sections for update existing enquiry" in {
      when(mockUserAnswers.contactReason) `thenReturn` Some("update_existing")
      when(mockUserAnswers.existingEnquiryCategory) `thenReturn` Some("council_tax")
      when(mockUserAnswers.refNumber) `thenReturn` None
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.anythingElse) `thenReturn` Some("a")

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.existingEnquiryCategory,
          checkYourAnswersHelper.refNumber,
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress,
          checkYourAnswersHelper.anythingElse
        ).flatten
      ))
    }

    "The user answers section builder produces sections with the business rates check your answers section when the enquiry category is business_rates" in {
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("a")
      when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("message"))

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.enquiryCategory,
          checkYourAnswersHelper.businessRatesSubcategory,
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress,
          checkYourAnswersHelper.tellUsMore()
        ).flatten
      ))
    }

    "The user answers section builder produces sections with the business rates check your answers section when the enquiry category is business_rates " +
      "and addressLine2 and county are None" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("a")
        when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("message"))

        val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
        val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
        result shouldBe Some(AnswerSection(
          None,
          Seq(
            checkYourAnswersHelper.enquiryCategory,
            checkYourAnswersHelper.businessRatesSubcategory,
            checkYourAnswersHelper.contactDetails,
            checkYourAnswersHelper.propertyAddress,
            checkYourAnswersHelper.tellUsMore()
          ).flatten
        ))
      }

    "The user answers section builder produces sections with the council tax check your answers section when the enquiry category is council_tax" in {

      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_property_demolished")
      when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("message"))

      val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
      val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
      result shouldBe Some(AnswerSection(
        None,
        Seq(
          checkYourAnswersHelper.enquiryCategory,
          checkYourAnswersHelper.councilTaxSubcategory,
          checkYourAnswersHelper.contactDetails,
          checkYourAnswersHelper.propertyAddress,
          checkYourAnswersHelper.tellUsMore()
        ).flatten
      ))
    }

    "The user answers section builder produces sections with the council tax check your answers section when the enquiry category is council_tax " +
      "and addressLine2 and county are None" in {

        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_property_demolished")
        when(mockUserAnswers.tellUsMore) `thenReturn` Some(TellUsMore("message"))

        val result                 = controller().userAnswersSectionBuilder(mockUserAnswers)
        val checkYourAnswersHelper = CheckYourAnswersHelper(mockUserAnswers)
        result shouldBe Some(AnswerSection(
          None,
          Seq(
            checkYourAnswersHelper.enquiryCategory,
            checkYourAnswersHelper.councilTaxSubcategory,
            checkYourAnswersHelper.contactDetails,
            checkYourAnswersHelper.propertyAddress,
            checkYourAnswersHelper.tellUsMore()
          ).flatten
        ))
      }

    "The user answers section builder returns None when giving an unrecognized enquiry category" in {
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("adsada")
      val result = controller().userAnswersSectionBuilder(mockUserAnswers)
      result shouldBe None
    }

    "The user answers section builder returns None when the enquiry category is None" in {
      when(mockUserAnswers.enquiryCategory) `thenReturn` None
      val result = controller().userAnswersSectionBuilder(mockUserAnswers)
      result shouldBe None
    }

    "return 500 and the error view for a reaching summary page with wrong enquiry or unknown enquiry" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "other"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_property_demolished"
      val tellUs                = TellUsMore("Hello")
      val validData             = Map(
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      intercept[Exception] {
        val result = controller(getRelevantData).onPageLoad()(getRequest)
        status(result)          shouldBe INTERNAL_SERVER_ERROR
        contentAsString(result) shouldBe internalServerError()(using getRequest, messages).toString
      }
    }

    "return 500 and the error view for a reaching summary page with no enquiry" in
      intercept[Exception] {
        val result = controller().onPageLoad()(getRequest)
        status(result)          shouldBe INTERNAL_SERVER_ERROR
        contentAsString(result) shouldBe internalServerError()(using getRequest, messages).toString
      }

  }

  override protected def beforeEach(): Unit =
    reset(mockUserAnswers)
    when(mockUserAnswers.contactReason) `thenReturn` None // Backward compatibility
