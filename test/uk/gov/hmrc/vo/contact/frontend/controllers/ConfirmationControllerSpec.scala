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

import play.api.libs.json.{JsString, Json}
import play.api.mvc.Call
import play.api.test.Helpers.*
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.vo.contact.frontend.FakeNavigator
import uk.gov.hmrc.vo.contact.frontend.connectors.{EmailConnector, LightweightContactEventsConnector}
import uk.gov.hmrc.vo.contact.frontend.controllers.ConfirmationController.{enquiryKey, whatHappensNextMessages}
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.{DataRequiredActionImpl, DataRetrievalAction, FakeDataRetrievalAction}
import uk.gov.hmrc.vo.contact.frontend.identifiers.*
import uk.gov.hmrc.vo.contact.frontend.models.*
import uk.gov.hmrc.vo.contact.frontend.utils.{MessageControllerComponentsHelpers, UserAnswers}
import uk.gov.hmrc.vo.contact.frontend.viewmodels.{AnswerRow, AnswerSection}
import uk.gov.hmrc.vo.contact.frontend.views.html
import uk.gov.hmrc.vo.contact.frontend.views.html.error.internal_server_error
import uk.gov.hmrc.vo.contact.frontend.views.html.{confirmation, error}

import scala.concurrent.Future
import scala.util.{Failure, Success}

class ConfirmationControllerSpec extends ControllerSpecBase:

  val mockUserAnswers: UserAnswers                     = mock[UserAnswers]
  val mockConnector: LightweightContactEventsConnector = mock[LightweightContactEventsConnector]
  val emailConnector: EmailConnector                   = inject[EmailConnector]
  val whatHappensExisting: Seq[String]                 = Seq("confirmation.existing.p1", "confirmation.existing.p2")
  val whatHappensNew: Seq[String]                      = Seq("confirmation.new.p1")

  val answerSectionExisting: AnswerSection = AnswerSection(
    None,
    List(
      AnswerRow("existingEnquiryCategory.heading", "existingEnquiryCategory.council_tax", true, ""),
      AnswerRow("refNumber.value", "VO1238983", true, ""),
      AnswerRow("contactDetails.title", "Test<br>test123@test.com<br>077777777777", false, ""),
      AnswerRow("propertyAddress.title", "123 test<br>someCity<br>bn12 2kj", false, ""),
      AnswerRow("anythingElse.checkYourAnswersLabel", "some message", false, "")
    )
  )

  val answerSectionNew: AnswerSection = AnswerSection(
    None,
    List(
      AnswerRow("enquiryCategory.checkYourAnswersLabel", "enquiryCategory.council_tax", true, ""),
      AnswerRow("councilTaxSubcategory.checkYourAnswersLabel", "councilTaxSubcategory.council_tax_changes", true, ""),
      AnswerRow("contactDetails.title", "Test<br>test123@test.com<br>077777777777", false, ""),
      AnswerRow("propertyAddress.title", "123 test<br>london<br>bn12 2kj", false, ""),
      AnswerRow("tellUsMore.checkYourAnswersLabel", "some message", false, "")
    )
  )

  def onwardRoute: Call = routes.EnquiryCategoryController.onPageLoad(NormalMode)

  def confirmation: html.confirmation                  = inject[confirmation]
  def internalServerError: error.internal_server_error = inject[internal_server_error]

  def controller(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap) =
    ConfirmationController(
      messagesApi,
      mockConnector,
      emailConnector,
      FakeNavigator(desiredRoute = onwardRoute),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      confirmation,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  val mockConnectorF: LightweightContactEventsConnector = mock[LightweightContactEventsConnector]

  def controllerF(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap) =
    ConfirmationController(
      messagesApi,
      mockConnectorF,
      emailConnector,
      FakeNavigator(desiredRoute = onwardRoute),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      confirmation,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  private def categoryAnswers(category: Option[String] = None, existingCategory: Option[String] = None): UserAnswers =
    val values = Seq(
      EnquiryCategoryId.toString         -> category,
      ExistingEnquiryCategoryId.toString -> existingCategory
    ).flatMap { case (key, value) => value.map(key -> JsString(_)) }.toMap

    UserAnswers(CacheMap(cacheMapId, values))

  "Confirmation Controller" should {

    "return 200 and the correct view for a GET" in {

      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_property_demolished"
      val tellUs                = TellUsMore("Hello")

      val contact = Contact(contactDetails, propertyAddress, ec, councilTaxSubcategory, tellUs.message)

      val validData = Map(
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs),
        AnswerSectionId.toString         -> Json.toJson(answerSectionNew)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK

      contentAsString(result) shouldBe confirmation(contact, answerSectionNew, whatHappensNew)(
        using getRequest,
        messages
      ).toString
    }

    "return 200 and the correct view for a existing enquiry GET" in {

      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "property_demolished"
      val message               = "Hello"

      val contact = Contact(contactDetails, propertyAddress, ec, councilTaxSubcategory, message)

      val validData = Map(
        ExistingEnquiryCategoryId.toString -> JsString(ec),
        CouncilTaxSubcategoryId.toString   -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString          -> Json.toJson(contactDetails),
        PropertyAddressId.toString         -> Json.toJson(propertyAddress),
        AnythingElseId.toString            -> Json.toJson(message),
        AnswerSectionId.toString           -> Json.toJson(answerSectionExisting)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK

      contentAsString(result) shouldBe confirmation(contact, answerSectionExisting, whatHappensExisting)(
        using getRequest,
        messages
      ).toString
    }

    "return 200 and the correct view for a GET when addressLine2 and county are None" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val propertyAddress       = PropertyAddress("a", None, "c", None, "f")
      val councilTaxSubcategory = "council_tax_property_demolished"
      val tellUs                = TellUsMore("Hello")

      val contact = Contact(contactDetails, propertyAddress, ec, councilTaxSubcategory, tellUs.message)

      val validData = Map(
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs),
        AnswerSectionId.toString         -> Json.toJson(answerSectionNew)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad()(getRequest)

      status(result) shouldBe OK

      contentAsString(result) shouldBe confirmation(contact, answerSectionNew, whatHappensNew)(
        using getRequest,
        messages
      ).toString
    }

    "redirect to Session Expired for a GET if not existing data is found" in {
      val result = controller(dontGetAnyData).onPageLoad()(getRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
    }

    "The enquiry key function produces a string with a businessRatesSubcategory string key when the enquiry category is business_rates" +
      " and the business_rates_other has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_other")

        val result                   = enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.startsWith("businessRatesSubcategory")
        isBusinessRatesSelection shouldBe true
      }

    "return enquiry keys for fair-rent and existing enquiry categories" in {
      enquiryKey(categoryAnswers(category = Some("fair_rent")))               shouldBe Right("fairRents")
      enquiryKey(categoryAnswers(existingCategory = Some("council_tax")))     shouldBe Right("councilTaxSubcategory")
      enquiryKey(categoryAnswers(existingCategory = Some("business_rates")))  shouldBe Right("businessRatesSubcategory")
      enquiryKey(categoryAnswers(existingCategory = Some("housing_benefit"))) shouldBe Right("housingBenefitSubcategory")
      enquiryKey(categoryAnswers(existingCategory = Some("fair_rent")))       shouldBe Right("fairRents")
      enquiryKey(categoryAnswers(existingCategory = Some("other")))           shouldBe Right("other")
    }

    "The enquiry key function produces a string with a councilTaxSubcategory key when the enquiry category is council_tax" +
      " and the council_tax_band has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_property_demolished")

        val result                = enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.startsWith("councilTaxSubcategory")
        isCouncilTaxSelection shouldBe true
      }

    "enquiryKey returns a string with a housingBenefitSubcategory key prefix when the enquiry category is housing_benefit" in {
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("housing_benefit")

      enquiryKey(mockUserAnswers) shouldBe Right("housingBenefitSubcategory")
    }

    "The enquiry key function produces a Left(Unknown enquiry category in enquiry key) when the enquiry category has not been selected" in {
      when(mockUserAnswers.enquiryCategory) `thenReturn` None
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_other")

      val result = enquiryKey(mockUserAnswers)
      result shouldBe Left("Unknown enquiry category in enquiry key")
    }

    "return 500 and the error view for a GET with unknown or wrong enquiry type" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "other"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_property_demolished"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      intercept[Exception] {
        val result = controller(getRelevantData).onPageLoad()(getRequest)

        status(result) shouldBe INTERNAL_SERVER_ERROR

        contentAsString(result) shouldBe internalServerError()(using getRequest, messages).toString
      }
    }

    "return 500 and the error view for a existing enquiry GET with unknown or wrong enquiry type" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "other"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "property_demolished"
      val message               = "Hello"

      val validData = Map(
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        AnythingElseId.toString          -> Json.toJson(message)
      )

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      intercept[Exception] {
        val result = controller(getRelevantData).onPageLoad()(getRequest)

        status(result) shouldBe INTERNAL_SERVER_ERROR

        contentAsString(result) shouldBe internalServerError()(using getRequest, messages).toString
      }
    }

    "return 500 and the error view for a GET with no enquiry type" in
      intercept[Exception] {
        val result = controller().onPageLoad()(getRequest)
        status(result)          shouldBe INTERNAL_SERVER_ERROR
        contentAsString(result) shouldBe internalServerError()(using getRequest, messages).toString
      }

    "return 500 and error view for a GET when the backend service call fails" in
      intercept[Exception] {
        val result = controllerF().onPageLoad()(getRequest)
        status(result)          shouldBe INTERNAL_SERVER_ERROR
        contentAsString(result) shouldBe internalServerError()(using getRequest, messages).toString
      }

    "return 303 and send email when form complete" in {
      val contactDetails        = ContactDetails("a", "c", "e")
      val ec                    = "council_tax"
      val propertyAddress       = PropertyAddress("a", Some("b"), "c", Some("d"), "f")
      val councilTaxSubcategory = "council_tax_property_demolished"
      val tellUs                = TellUsMore("Hello")

      val validData = Map(
        EnquiryCategoryId.toString       -> JsString(ec),
        CouncilTaxSubcategoryId.toString -> JsString(councilTaxSubcategory),
        ContactDetailsId.toString        -> Json.toJson(contactDetails),
        PropertyAddressId.toString       -> Json.toJson(propertyAddress),
        TellUsMoreId.toString            -> Json.toJson(tellUs)
      )

      when(mockConnector.send(any[Contact], any[UserAnswers])(using any[HeaderCarrier])) `thenReturn` Future.successful(Success(OK))

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoadSendEmail()(getRequest)

      status(result) shouldBe SEE_OTHER
    }

    "fail when sending an email without contact details" in {
      val result = controller(FakeDataRetrievalAction(Some(CacheMap(cacheMapId, Map.empty)))).onPageLoadSendEmail()(getRequest)

      intercept[Exception](status(result))
    }

    "fail when email confirmation is requested for an unsupported enquiry category" in {
      val validData = Map(
        EnquiryCategoryId.toString -> JsString("other"),
        ContactDetailsId.toString  -> Json.toJson(ContactDetails("a", "c", "e")),
        PropertyAddressId.toString -> Json.toJson(PropertyAddress("a", None, "c", None, "f")),
        TellUsMoreId.toString      -> Json.toJson(TellUsMore("Details"))
      )
      when(mockConnector.send(any[Contact], any[UserAnswers])(using any[HeaderCarrier]))
        .thenReturn(Future.successful(Success(OK)))
      val result    = controller(FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))).onPageLoadSendEmail()(getRequest)

      intercept[Exception](status(result))
    }

    "fail when the contact-events service returns a failure" in {
      val validData = Map(
        EnquiryCategoryId.toString       -> JsString("council_tax"),
        CouncilTaxSubcategoryId.toString -> JsString("council_tax_property_demolished"),
        ContactDetailsId.toString        -> Json.toJson(ContactDetails("a", "c", "e")),
        PropertyAddressId.toString       -> Json.toJson(PropertyAddress("a", None, "c", None, "f")),
        TellUsMoreId.toString            -> Json.toJson(TellUsMore("Details"))
      )
      when(mockConnector.send(any[Contact], any[UserAnswers])(using any[HeaderCarrier]))
        .thenReturn(Future.successful(Failure(RuntimeException("send failed"))))
      val result    = controller(FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))).onPageLoadSendEmail()(getRequest)

      intercept[Exception](status(result))
    }

    "will return correct messages if a new enquiry" in {
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
      when(mockUserAnswers.existingEnquiryCategory) `thenReturn` None

      val result = whatHappensNextMessages(mockUserAnswers)

      result shouldBe whatHappensNew
    }

    "will return correct messages if an existing enquiry" in {
      when(mockUserAnswers.enquiryCategory) `thenReturn` None
      when(mockUserAnswers.existingEnquiryCategory) `thenReturn` Some("council_tax")

      val result = whatHappensNextMessages(mockUserAnswers)

      result shouldBe whatHappensExisting
    }

    "will return empty string if new and existing enquiry are both defined in the cache" in {
      when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
      when(mockUserAnswers.existingEnquiryCategory) `thenReturn` Some("council_tax")

      val result = whatHappensNextMessages(mockUserAnswers)

      result shouldBe Seq.empty[String]
    }
  }
