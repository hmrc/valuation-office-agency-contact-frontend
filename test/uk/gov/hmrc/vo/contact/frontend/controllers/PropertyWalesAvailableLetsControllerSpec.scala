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
import play.api.libs.json.JsString
import play.api.mvc.Call
import play.api.test.Helpers.*
import uk.gov.hmrc.vo.contact.frontend.FakeNavigator
import uk.gov.hmrc.vo.contact.frontend.connectors.FakeDataCacheConnector
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.{DataRequiredActionImpl, DataRetrievalAction, FakeDataRetrievalAction}
import uk.gov.hmrc.vo.contact.frontend.forms.{PropertyEnglandAvailableLetsForm, PropertyWalesAvailableLetsForm}
import uk.gov.hmrc.vo.contact.frontend.identifiers.*
import uk.gov.hmrc.vo.contact.frontend.models.{CacheMap, NormalMode}
import uk.gov.hmrc.vo.contact.frontend.utils.{MessageControllerComponentsHelpers, UserAnswers}
import uk.gov.hmrc.vo.contact.frontend.views.html
import uk.gov.hmrc.vo.contact.frontend.views.html.propertyWalesAvailableLets
import uk.gov.hmrc.vo.contact.frontend.views.html.{propertyWalesAvailableLets as property_wales_available_lets, propertyWalesLets as wales_lets, propertyWalesLetsNoAction as property_wales_lets_no_action}
import uk.gov.hmrc.vo.service.connectors.AuditService

class PropertyWalesAvailableLetsControllerSpec extends ControllerSpecBase:

  def propertyWalesLets140DaysEnquiry: propertyWalesAvailableLets = inject[property_wales_available_lets]
  def propertyWalesLets: html.propertyWalesLets                   = inject[wales_lets]
  def propertyWalesLetsNoAction: html.propertyWalesLetsNoAction   = inject[property_wales_lets_no_action]
  def auditService: AuditService                                  = inject[AuditService]

  def onwardRoute: Call = routes.EnquiryCategoryController.onPageLoad(NormalMode)

  def controller(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap) =
    PropertyWalesAvailableLetsController(
      messagesApi,
      auditService,
      FakeDataCacheConnector,
      FakeNavigator(desiredRoute = onwardRoute),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      propertyWalesLets140DaysEnquiry,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  def wales140DaysBackLink: String = uk.gov.hmrc.vo.contact.frontend.controllers.routes.PropertyWalesActualLetsController.onPageLoad.url

  def viewAsString(form: Form[String] = PropertyEnglandAvailableLetsForm()): String =
    propertyWalesLets140DaysEnquiry(form)(using getRequest, messages).toString

  "PropertyWalesLets140DaysController" should {

    "return OK and the correct view for a GET" in {
      val result = controller().onPageLoad(getRequest)

      status(result) shouldBe OK
    }

    "populate the view correctly on a GET when the question has previously been answered" in {
      val validData       = Map(PropertyWalesAvailableLetsId.toString -> JsString(PropertyWalesAvailableLetsForm.options.head.value))
      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad(getRequest)

      contentAsString(result) shouldBe viewAsString(PropertyWalesAvailableLetsForm().fill(PropertyWalesAvailableLetsForm.options.head.value))
    }

    "redirect to no action page when valid data is submitted" in {
      val postRequest = getRequest.withFormUrlEncodedBody(("value", PropertyWalesAvailableLetsForm.options.head.value))

      val result = controller().onPageLoad(postRequest)

      status(result) shouldBe OK
    }

    "redirect to the next page when valid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", PropertyWalesAvailableLetsForm.options.head.value))

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result) shouldBe SEE_OTHER
    }

    "return a Bad Request and errors when invalid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", "invalid value"))
      val boundForm   = PropertyWalesAvailableLetsForm().bind(Map("value" -> "invalid value"))

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result)          shouldBe BAD_REQUEST
      contentAsString(result) shouldBe viewAsString(boundForm)
    }

    "redirect to Session Expired for a GET if no existing data is found" in {
      val result = controller(dontGetAnyData).onPageLoad(getRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
    }

    "redirect to Session Expired for a POST if no existing data is found" in {
      val postRequest = getRequest.withFormUrlEncodedBody(("value", PropertyWalesAvailableLetsForm.options.head.value))
      val result      = controller(dontGetAnyData).onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
    }

    "link from the 140-days answer to the actual-lets question" in {
      val answers = walesAnswers("yes", Some("no"))

      controller().enquiryBackLink(answers) shouldBe Right(routes.PropertyWalesActualLetsController.onPageLoad.url)
    }

    "link from a negative 140-days answer to the same question" in {
      controller().enquiryBackLink(walesAnswers("no", None)) shouldBe Right(routes.PropertyWalesAvailableLetsController.onPageLoad.url)
    }

    "return an error for answers outside the Wales lettings journey" in {
      controller().enquiryBackLink(UserAnswers(emptyCacheMap)) shouldBe Left("Unknown enquiry category in enquiry key")
    }
  }

  private def walesAnswers(availableLets: String, actualLets: Option[String]): UserAnswers =
    val answers = Map(
      EnquiryCategoryId.toString            -> JsString("business_rates"),
      BusinessRatesSubcategoryId.toString   -> JsString("business_rates_self_catering"),
      BusinessRatesSelfCateringId.toString  -> JsString("wales"),
      PropertyWalesAvailableLetsId.toString -> JsString(availableLets)
    ) ++ actualLets.map(value => PropertyWalesActualLetsId.toString -> JsString(value))

    UserAnswers(CacheMap(cacheMapId, answers))
