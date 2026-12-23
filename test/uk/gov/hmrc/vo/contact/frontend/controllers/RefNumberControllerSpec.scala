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
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.*
import uk.gov.hmrc.vo.contact.frontend.forms.RefNumberForm
import uk.gov.hmrc.vo.contact.frontend.identifiers.RefNumberId
import uk.gov.hmrc.vo.contact.frontend.models.{CacheMap, NormalMode}
import uk.gov.hmrc.vo.contact.frontend.models.requests.DataRequest
import uk.gov.hmrc.vo.contact.frontend.utils.{MessageControllerComponentsHelpers, UserAnswers}
import uk.gov.hmrc.vo.contact.frontend.views.html
import uk.gov.hmrc.vo.contact.frontend.views.html.refNumber as ref_number

class RefNumberControllerSpec extends ControllerSpecBase:

  def refNumber: html.refNumber = inject[ref_number]

  def onwardRoute: Call = routes.RefNumberController.onPageLoad

  def controller(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap) =
    RefNumberController(
      messagesApi,
      FakeDataCacheConnector,
      FakeNavigator(desiredRoute = onwardRoute),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      refNumber,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  def viewAsString(form: Form[Option[String]] = RefNumberForm()): String = refNumber(form)(using getRequest, messages).toString

  "RefNumberController Controller" should {

    "return OK and the correct view for a GET" in {
      val result = controller().onPageLoad(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe viewAsString()
    }

    "populate the view correctly on a GET when the question has previously been answered" in {
      val validData       = Map(RefNumberId.toString -> JsString("VO123"))
      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad(getRequest)

      contentAsString(result) shouldBe viewAsString(RefNumberForm().fill(Option("VO123")))
    }

    "redirect to the next page when valid data is submitted" in {
      val postRequest = getRequest.withFormUrlEncodedBody(("value", "VO123"))
      val result      = controller().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(onwardRoute.url)
    }

    "allow the optional reference number to be omitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody()

      status(controller().onSubmit(NormalMode)(postRequest)) shouldBe SEE_OTHER
    }

    "return a Bad Request when the bound reference number form has errors" in {
      val form    = RefNumberForm().withError("value", "error")
      val request = DataRequest(getRequest, cacheMapId, UserAnswers(emptyCacheMap))

      status(controller().submitForm(form, NormalMode)(using request, messages)) shouldBe BAD_REQUEST
    }

  }
