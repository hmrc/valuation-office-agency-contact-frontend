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

import play.api.data.Form
import play.api.libs.json.{JsString, Json}
import play.api.mvc.Call
import play.api.test.Helpers.*
import uk.gov.hmrc.vo.contact.frontend.FakeNavigator
import uk.gov.hmrc.vo.contact.frontend.connectors.FakeDataCacheConnector
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.*
import uk.gov.hmrc.vo.contact.frontend.forms.TellUsMoreForm
import uk.gov.hmrc.vo.contact.frontend.identifiers.*
import uk.gov.hmrc.vo.contact.frontend.models.*
import uk.gov.hmrc.vo.contact.frontend.utils.{MessageControllerComponentsHelpers, UserAnswers}
import uk.gov.hmrc.vo.contact.frontend.views.html
import uk.gov.hmrc.vo.contact.frontend.views.html.error.internal_server_error
import uk.gov.hmrc.vo.contact.frontend.views.html.{error, tellUsMore as tell_us_more}

class TellUsMoreControllerSpec extends ControllerSpecBase:

  val mockUserAnswers: UserAnswers = mock[UserAnswers]

  val backLink: String = uk.gov.hmrc.vo.contact.frontend.controllers.routes.TellUsMoreController.onPageLoad(NormalMode).url

  def tellUsMore: html.tellUsMore                      = inject[tell_us_more]
  def internalServerError: error.internal_server_error = inject[internal_server_error]

  def onwardRoute: Call = routes.EnquiryCategoryController.onPageLoad(NormalMode)

  def controller(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap) =
    TellUsMoreController(
      messagesApi,
      FakeDataCacheConnector,
      FakeNavigator(desiredRoute = onwardRoute),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      tellUsMore,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  def viewAsString(form: Form[TellUsMore] = TellUsMoreForm(), msg: String = ""): String =
    tellUsMore(form, NormalMode, msg, backLink)(using getRequest, messages).toString

  private def answers(
    councilTax: Option[String] = None,
    businessRates: Option[String] = None,
    fairRent: Option[String] = None,
    poorRepair: Option[String] = None,
    annexe: Option[String] = None,
    selfContained: Option[String] = None,
    cookingAndWashing: Option[String] = None,
    jurisdiction: Option[String] = None,
    englandAvailable: Option[String] = None,
    walesAvailable: Option[String] = None,
    walesActual: Option[String] = None
  ): UserAnswers =
    val values = Seq(
      CouncilTaxSubcategoryId.toString                -> councilTax,
      BusinessRatesSubcategoryId.toString             -> businessRates,
      FairRentEnquiryId.toString                      -> fairRent,
      CouncilTaxPropertyPoorRepairId.toString         -> poorRepair,
      CouncilTaxAnnexeEnquiryId.toString              -> annexe,
      CouncilTaxAnnexeSelfContainedEnquiryId.toString -> selfContained,
      CouncilTaxAnnexeHaveCookingId.toString          -> cookingAndWashing,
      BusinessRatesSelfCateringId.toString            -> jurisdiction,
      PropertyEnglandAvailableLetsId.toString         -> englandAvailable,
      PropertyWalesAvailableLetsId.toString           -> walesAvailable,
      PropertyWalesActualLetsId.toString              -> walesActual
    ).flatMap { case (key, value) => value.map(key -> JsString(_)) }.toMap

    UserAnswers(CacheMap(cacheMapId, values))

  "TellUsMore Controller" should {

    "return OK and the correct view for a GET" in {
      val validData       = Map(EnquiryCategoryId.toString -> JsString("council_tax"), CouncilTaxSubcategoryId.toString -> JsString("council_tax_calculated"))
      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))
      val result          = controller(getRelevantData).onPageLoad(NormalMode)(getRequest)

      status(result) shouldBe OK
    }

    "populate the form with an existing Tell Us More answer" in {
      val validData = Map(
        EnquiryCategoryId.toString       -> JsString("council_tax"),
        CouncilTaxSubcategoryId.toString -> JsString("council_tax_property_demolished"),
        TellUsMoreId.toString            -> Json.toJson(TellUsMore("Previously answered"))
      )
      val result    = controller(FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))).onPageLoad(NormalMode)(getRequest)

      status(result) shouldBe OK
    }

    "select the required error message based on earlier answers" in {
      controller().requiredErrorMessage(answers(poorRepair = Some("poor_repair")))             shouldBe "error.tellUsMore.poorRepair.required"
      controller().requiredErrorMessage(answers(councilTax = Some("council_tax_area_change"))) shouldBe "error.tellUsMore.areaChanged.required"
      controller().requiredErrorMessage(UserAnswers(emptyCacheMap))                            shouldBe "error.tell_us_more.required"
    }

    "select the correct back link for all supported enquiry paths" in {
      val changeValuation = answers(businessRates = Some("business_rates_change_valuation"), jurisdiction = Some("wales"))
      val changes         = answers(businessRates = Some("business_rates_changes"), jurisdiction = Some("england"))
      val demolished      = answers(businessRates = Some("business_rates_demolished"), jurisdiction = Some("wales"))
      val cases           = Seq(
        answers(councilTax = Some("council_tax_business_uses"))                                                                                              -> routes.DatePropertyChangedController.onPageLoad().url,
        answers(councilTax = Some("council_tax_other"))                                                                                                      -> routes.CouncilTaxSubcategoryController.onPageLoad(NormalMode).url,
        answers(councilTax = Some("council_tax_annexe"), annexe = Some("added"), selfContained = Some("yes"), cookingAndWashing = Some("yes"))               ->
          routes.CouncilTaxAnnexeController.onSelfContainedPageLoad().url,
        answers(councilTax = Some("council_tax_annexe"), annexe = Some("added"), selfContained = Some("yes"), cookingAndWashing = Some("no"))                ->
          routes.CouncilTaxAnnexeController.onFacilitiesPageLoad().url,
        answers(councilTax = Some("council_tax_annexe"), annexe = Some("added"), selfContained = Some("no"))                                                 ->
          routes.CouncilTaxAnnexeController.onNotSelfContainedPageLoad().url,
        answers(councilTax = Some("council_tax_annexe"), annexe = Some("removed"))                                                                           -> routes.CouncilTaxAnnexeController.onRemovedPageLoad().url,
        answers(councilTax = Some("council_tax_bill"))                                                                                                       -> routes.CouncilTaxBillController.onPageLoad().url,
        answers(councilTax = Some("council_tax_band_too_high"))                                                                                              -> routes.CouncilTaxBandTooHighController.onPageLoad().url,
        answers(councilTax = Some("council_tax_band_for_new"))                                                                                               -> routes.CouncilTaxBandForNewController.onPageLoad().url,
        answers(councilTax = Some("council_tax_property_empty"))                                                                                             -> routes.PropertyEmptyController.onPageLoad().url,
        answers(councilTax = Some("council_tax_property_poor_repair"))                                                                                       -> routes.PropertyWindWaterController.onPageLoad().url,
        answers(councilTax = Some("council_tax_property_split_merge"))                                                                                       -> routes.PropertySplitMergeController.onPageLoad().url,
        answers(councilTax = Some("council_tax_property_demolished"))                                                                                        -> routes.PropertyDemolishedController.onPageLoad().url,
        answers(councilTax = Some("council_tax_area_change"))                                                                                                -> routes.PropertyPermanentChangesController.onPageLoad().url,
        changeValuation                                                                                                                                      -> uk.gov.hmrc.vo.contact.frontend.journey.pages.EnglandOrWalesPropertyRouter.nextPage(changeValuation).url,
        answers(businessRates = Some("business_rates_from_home"))                                                                                            -> routes.DatePropertyChangedController.onPageLoad().url,
        answers(businessRates = Some("business_rates_not_used"))                                                                                             -> routes.DatePropertyChangedController.onPageLoad().url,
        answers(businessRates = Some("business_rates_bill"))                                                                                                 -> routes.BusinessRatesBillController.onPageLoad().url,
        answers(businessRates = Some("business_rates_self_catering"), jurisdiction = Some("england"), englandAvailable = Some("yes"))                        ->
          routes.BusinessRatesSelfCateringController.onEngLetsPageLoad.url,
        answers(businessRates = Some("business_rates_self_catering"), jurisdiction = Some("england"), englandAvailable = Some("no"))                         ->
          routes.PropertyEnglandLetsNoActionController.onPageLoad.url,
        answers(businessRates = Some("business_rates_self_catering"), jurisdiction = Some("wales"), walesAvailable = Some("no"))                             ->
          routes.PropertyWalesLetsNoActionController.onPageLoad.url,
        answers(businessRates = Some("business_rates_self_catering"), jurisdiction = Some("wales"), walesAvailable = Some("yes"), walesActual = Some("yes")) ->
          routes.BusinessRatesSelfCateringController.onWalLetsPageLoad.url,
        answers(businessRates = Some("business_rates_self_catering"), jurisdiction = Some("wales"), walesAvailable = Some("yes"), walesActual = Some("no"))  ->
          routes.PropertyWalesLetsNoActionController.onPageLoad.url,
        changes                                                                                                                                              -> uk.gov.hmrc.vo.contact.frontend.journey.pages.EnglandOrWalesPropertyRouter.nextPage(changes).url,
        demolished                                                                                                                                           -> uk.gov.hmrc.vo.contact.frontend.journey.pages.EnglandOrWalesPropertyRouter.nextPage(demolished).url,
        answers(businessRates = Some("business_rates_valuation"))                                                                                            -> routes.BusinessRatesSubcategoryController.onValuationPageLoad.url,
        answers(businessRates = Some("business_rates_property_empty"))                                                                                       -> routes.PropertyEmptyController.onBusinessRatesPageLoad().url,
        answers(businessRates = Some("business_rates_other"))                                                                                                -> routes.BusinessRatesSubcategoryController.onPageLoad(NormalMode).url,
        answers(fairRent = Some("submit_new_application"))                                                                                                   -> routes.FairRentEnquiryController.onFairRentEnquiryNew.url,
        answers(fairRent = Some("check_fair_rent_register"))                                                                                                 -> routes.FairRentEnquiryController.onFairRentEnquiryCheck.url,
        answers(fairRent = Some("other_request"))                                                                                                            -> routes.FairRentEnquiryController.onPageLoad.url,
        UserAnswers(emptyCacheMap)                                                                                                                           -> routes.PropertyAddressController.onPageLoad(NormalMode).url
      )

      cases.foreach { case (userAnswers, expected) =>
        controller().backLink(userAnswers, NormalMode) shouldBe expected
      }
    }

    "The enquiry key function produces a string with a tell us more tellUsMore.business.other key when the enquiry category is business_rates" +
      " and the business_rates_other has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_other")

        val result                   = controller().enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.endsWith("tellUsMore.business.other")
        isBusinessRatesSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more tellUsMore.business.other key when the enquiry category is business_rates" +
      " and the business_rates_from_home has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_from_home")

        val result                   = controller().enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.endsWith("tellUsMore.business")
        isBusinessRatesSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more tellUsMore.business.other key when the enquiry category is business_rates" +
      " and the business_rates_change_valuation has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_change_valuation")

        val result                   = controller().enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.endsWith("tellUsMore.business.other")
        isBusinessRatesSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more tellUsMore.business.other key when the enquiry category is business_rates" +
      " and the business_rates_bill has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_bill")

        val result                   = controller().enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.endsWith("tellUsMore.business.other")
        isBusinessRatesSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more tellUsMore.business.other key when the enquiry category is business_rates" +
      " and the business_rates_changes has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_changes")

        val result                   = controller().enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.endsWith("tellUsMore.business.other")
        isBusinessRatesSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more tellUsMore.business.other key when the enquiry category is business_rates" +
      " and the business_rates_property_empty has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_property_empty")

        val result                   = controller().enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.endsWith("tellUsMore.business.other")
        isBusinessRatesSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more tellUsMore.business.other key when the enquiry category is business_rates" +
      " and the business_rates_valuation has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_valuation")

        val result                   = controller().enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.endsWith("tellUsMore.business.other")
        isBusinessRatesSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more tellUsMore.business.other key when the enquiry category is business_rates" +
      " and the business_rates_demolished has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_demolished")

        val result                   = controller().enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.endsWith("tellUsMore.business.other")
        isBusinessRatesSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more tellUsMore.business.other key when the enquiry category is business_rates" +
      " and the business_rates_not_used has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_not_used")

        val result                   = controller().enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.endsWith("tellUsMore.business.other")
        isBusinessRatesSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more tellUsMore.business.other key when the enquiry category is business_rates" +
      " and the business_rates_self_catering has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_self_catering")

        val result                   = controller().enquiryKey(mockUserAnswers)
        val isBusinessRatesSelection = result.toOption.get.endsWith("tellUsMore.business.other")
        isBusinessRatesSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more ct-reference key when the enquiry category is council_tax" +
      " and the council_tax_band has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("business_rates_change_valuation")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.ct-reference")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more ct-reference key when the enquiry category is council_tax" +
      " and the council_tax_band has been selected1" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("business_rates")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("council_tax_band")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.ndr-reference")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more poorRepair key when the enquiry category is council_tax" +
      " and the council_tax_property_poor_repair has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_property_poor_repair")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.general")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more other key when the enquiry category is council_tax" +
      " and the council_tax_other has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_other")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.other")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more areaChange key when the enquiry category is council_tax" +
      " and the council_tax_area_change has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_area_change")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.general")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more areaChange key when the enquiry category is council_tax" +
      " and the council_tax_annexe has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_annexe")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.general")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more areaChange key when the enquiry category is council_tax" +
      " and the council_tax_bill has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_bill")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.general")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more areaChange key when the enquiry category is council_tax" +
      " and the council_tax_band_too_high has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_band_too_high")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.general")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more areaChange key when the enquiry category is council_tax" +
      " and the council_tax_band_for_new has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_band_for_new")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.general")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more areaChange key when the enquiry category is council_tax" +
      " and the council_tax_property_empty has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_property_empty")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.general")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more areaChange key when the enquiry category is council_tax" +
      " and the council_tax_property_split_merge has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_property_split_merge")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.general")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more areaChange key when the enquiry category is council_tax" +
      " and the council_tax_property_demolished has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_property_demolished")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.general")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more business key when the enquiry category is council_tax" +
      " and the council_tax_business_uses has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("council_tax")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.councilTaxSubcategory) `thenReturn` Some("council_tax_business_uses")

        val result                = controller().enquiryKey(mockUserAnswers)
        val isCouncilTaxSelection = result.toOption.get.endsWith("tellUsMore.business")
        isCouncilTaxSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more fair rent key when the enquiry category is fair rent" +
      " and the submit new application has been selected1" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("fair_rent")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.fairRentEnquiryEnquiry) `thenReturn` Some("submit_new_application")

        val result              = controller().enquiryKey(mockUserAnswers)
        val isFairRentSelection = result.toOption.get.endsWith("tellUsMore.fairRent")
        isFairRentSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more fair rent key when the enquiry category is fair rent" +
      " and the check fair rent register has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("fair_rent")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.fairRentEnquiryEnquiry) `thenReturn` Some("check_fair_rent_register")

        val result              = controller().enquiryKey(mockUserAnswers)
        val isFairRentSelection = result.toOption.get.endsWith("tellUsMore.fairRent")
        isFairRentSelection shouldBe true
      }

    "The enquiry key function produces a string with a tell us more fair rent key when the enquiry category is fair rent" +
      " and the other request has been selected" in {
        when(mockUserAnswers.enquiryCategory) `thenReturn` Some("fair_rent")
        when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
        when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", None, "a", None, "a"))
        when(mockUserAnswers.fairRentEnquiryEnquiry) `thenReturn` Some("other_request")

        val result              = controller().enquiryKey(mockUserAnswers)
        val isFairRentSelection = result.toOption.get.endsWith("tellUsMore.fairRent")
        isFairRentSelection shouldBe true
      }

    "The enquiry key function produces a Left(Unknown enquiry category in enquiry key) when the enquiry category has not been selected" in {
      when(mockUserAnswers.enquiryCategory) `thenReturn` None
      when(mockUserAnswers.contactDetails) `thenReturn` Some(ContactDetails("a", "c", "e"))
      when(mockUserAnswers.propertyAddress) `thenReturn` Some(PropertyAddress("a", Some("a"), "a", Some("a"), "a"))
      when(mockUserAnswers.businessRatesSubcategory) `thenReturn` Some("business_rates_other")

      val result = controller().enquiryKey(mockUserAnswers)
      result shouldBe Left("Unknown enquiry category in enquiry key")
    }

    "redirect to the next page when valid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("message", "value 1"))

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(onwardRoute.url)
    }

    "return a Bad Request and errors when invalid data is submitted" in {
      val validData = Map(EnquiryCategoryId.toString -> JsString("council_tax"), CouncilTaxSubcategoryId.toString -> JsString("council_tax_calculated"))

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val postRequest = getRequest.withFormUrlEncodedBody(("value", "invalid value"))

      val result = controller(getRelevantData).onSubmit(NormalMode)(postRequest)

      status(result) shouldBe BAD_REQUEST
    }

    "redirect to Session Expired for a GET if no existing data is found" in {
      val result = controller(dontGetAnyData).onPageLoad(NormalMode)(getRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
    }

    "redirect to Session Expired for a POST if no existing data is found" in {
      val postRequest = getRequest.withFormUrlEncodedBody(("message", "value 1"))
      val result      = controller(dontGetAnyData).onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
    }

    "return 500 and the error view for a GET with wrong or unknown enquiry type" in {
      val validData = Map(EnquiryCategoryId.toString -> JsString("other"), CouncilTaxSubcategoryId.toString -> JsString("council_tax_calculated"))

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))
      intercept[Exception] {
        val result = controller(getRelevantData).onPageLoad(NormalMode)(getRequest)
        status(result)          shouldBe INTERNAL_SERVER_ERROR
        contentAsString(result) shouldBe internalServerError()(using getRequest, messages).toString
      }
    }

    "return 500 and the error view for a GET with no enquiry type" in
      intercept[Exception] {
        val result = controller().onPageLoad(NormalMode)(getRequest)
        status(result)          shouldBe INTERNAL_SERVER_ERROR
        contentAsString(result) shouldBe internalServerError()(using getRequest, messages).toString
      }

    "return Redirect for initAndStart" in {
      val emptyData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, Map.empty)))

      val result = controller(emptyData).initAndStart(getRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.RefNumberController.onPageLoad.url)
    }

  }
