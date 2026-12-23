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
import uk.gov.hmrc.vo.contact.frontend.connectors.{DataCacheConnector, FakeDataCacheConnector}
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.{DataRequiredActionImpl, DataRetrievalAction, FakeDataRetrievalAction}
import uk.gov.hmrc.vo.contact.frontend.forms.DatePropertyChangedForm.datePropertyChangedForm
import uk.gov.hmrc.vo.contact.frontend.identifiers.{BusinessRatesSubcategoryId, CouncilTaxSubcategoryId, DatePropertyChangedId}
import uk.gov.hmrc.vo.contact.frontend.models.{CacheMap, NormalMode}
import uk.gov.hmrc.vo.contact.frontend.utils.{MessageControllerComponentsHelpers, UserAnswers}
import uk.gov.hmrc.vo.contact.frontend.views.html.datePropertyChanged

import java.time.LocalDate
import scala.concurrent.Future

class DatePropertyChangedControllerSpec extends ControllerSpecBase:

  private def datePropertyChangedView = inject[datePropertyChanged]

  private def routePoorRepair: Call = routes.PropertyWindWaterController.onPageLoad()
  private def routeBusiness: Call   = routes.CouncilTaxBusinessController.onPageLoad()
  private def routeAreaChange: Call = routes.CouncilTaxSubcategoryController.onPageLoad(NormalMode)

  private def controllerPoorRepair(
    dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap,
    connector: DataCacheConnector = FakeDataCacheConnector
  ) =
    DatePropertyChangedController(
      messagesApi,
      connector,
      FakeNavigator(desiredRoute = routePoorRepair),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      datePropertyChangedView,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  private def controllerBusiness(dataRetrievalAction: DataRetrievalAction) =
    DatePropertyChangedController(
      messagesApi,
      FakeDataCacheConnector,
      FakeNavigator(desiredRoute = routeBusiness),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      datePropertyChangedView,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  private def controllerAreaChange(dataRetrievalAction: DataRetrievalAction) =
    DatePropertyChangedController(
      messagesApi,
      FakeDataCacheConnector,
      FakeNavigator(desiredRoute = routeAreaChange),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      datePropertyChangedView,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  private def viewBusinessAsString(form: Form[Option[LocalDate]] = datePropertyChangedForm): String =
    datePropertyChangedView(form, "datePropertyChanged.business", routeAreaChange.url)(using getRequest, messages).toString

  private def viewAreaChangeAsString(form: Form[Option[LocalDate]] = datePropertyChangedForm): String =
    datePropertyChangedView(form, "datePropertyChanged.areaChange", routeAreaChange.url)(using getRequest, messages).toString

  "DatePropertyChangedController Controller" should {

    "return OK and the date view for business sub category" in {
      val validData = Map(CouncilTaxSubcategoryId.toString -> JsString("council_tax_business_uses"))

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controllerBusiness(getRelevantData).onPageLoad(NormalMode)(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe viewBusinessAsString()
    }

    "return OK and the date view for area change sub category" in {
      val validData = Map(CouncilTaxSubcategoryId.toString -> JsString("council_tax_area_change"))

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controllerAreaChange(getRelevantData).onPageLoad(NormalMode)(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe viewAreaChangeAsString()
    }

    "populate the date view when a date has already been saved" in {
      val date    = LocalDate.of(2020, 1, 2)
      val answers = FakeDataRetrievalAction(Some(CacheMap(
        cacheMapId,
        Map(
          BusinessRatesSubcategoryId.toString -> JsString("business_rates_from_home"),
          DatePropertyChangedId.toString      -> Json.toJson(date)
        )
      )))
      val result  = controllerBusiness(answers).onPageLoad(NormalMode)(getRequest)

      status(result) shouldBe OK
    }

    "redirect to the next page when valid data is submitted" in {
      val date        = LocalDate.of(2021, 1, 1)
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(datePropertyChangedForm.fill(Some(date)).data.toSeq*)

      val result = controllerPoorRepair().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routePoorRepair.url)
    }

    "remove a previously saved date when no date is submitted" in {
      val postRequest = getRequest.withMethod("POST")
      val result      = controllerPoorRepair().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routePoorRepair.url)
    }

    "use an empty cache map when the cache connector has no stored answers" in {
      val connector = mock[DataCacheConnector]
      when(connector.remove(cacheMapId, DatePropertyChangedId.toString)).thenReturn(Future.successful(true))
      when(connector.fetch(cacheMapId)).thenReturn(Future.successful(None))

      val result = controllerPoorRepair(connector = connector).onSubmit(NormalMode)(getRequest.withMethod("POST"))

      status(result) shouldBe SEE_OTHER
      verify(connector).fetch(cacheMapId)
    }

    "return a Bad Request when an invalid date is submitted" in {
      val formData    = datePropertyChangedForm.fill(Some(LocalDate.of(2021, 2, 1))).data.map { case (key, value) =>
        key -> (if key.endsWith("-day") then "not-a-day" else value)
      }
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(formData.toSeq*)
      val answers     = FakeDataRetrievalAction(Some(CacheMap(
        cacheMapId,
        Map(
          CouncilTaxSubcategoryId.toString -> JsString("council_tax_business_uses")
        )
      )))

      status(controllerPoorRepair(answers).onSubmit(NormalMode)(postRequest)) shouldBe BAD_REQUEST
    }

    "use the business rates subcategory routes for enquiry keys and back links" in {
      val answersFromHome = UserAnswers(CacheMap(cacheMapId, Map(BusinessRatesSubcategoryId.toString -> JsString("business_rates_from_home"))))
      val answersNotUsed  = UserAnswers(CacheMap(cacheMapId, Map(BusinessRatesSubcategoryId.toString -> JsString("business_rates_not_used"))))

      controllerBusiness(getEmptyCacheMap).enquiryKey(answersFromHome)                      shouldBe Right("datePropertyChanged.business")
      controllerBusiness(getEmptyCacheMap).enquiryKey(answersNotUsed)                       shouldBe Right("datePropertyChanged.notUsed")
      controllerBusiness(getEmptyCacheMap).backLink(answersFromHome, NormalMode)            shouldBe routes.BusinessRatesSubcategoryController.onPageLoad(NormalMode).url
      controllerBusiness(getEmptyCacheMap).backLink(answersNotUsed, NormalMode)             shouldBe routes.BusinessRatesPropertyController.onPageLoad().url
      controllerBusiness(getEmptyCacheMap).backLink(UserAnswers(emptyCacheMap), NormalMode) shouldBe routes.EnquiryCategoryController.onPageLoad(NormalMode).url
    }

    "return error page if no existing data is found" in {
      val result = controllerPoorRepair(dontGetAnyData).onPageLoad(NormalMode)(getRequest)
      status(result) shouldBe SEE_OTHER
    }

    "redirect to Session Expired for a POST if no existing data is found" in {
      val validData = Map(CouncilTaxSubcategoryId.toString -> JsString("error"))

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controllerPoorRepair(getRelevantData).onPageLoad(NormalMode)(getRequest)

      an[RuntimeException] should be thrownBy status(result)
    }
  }
