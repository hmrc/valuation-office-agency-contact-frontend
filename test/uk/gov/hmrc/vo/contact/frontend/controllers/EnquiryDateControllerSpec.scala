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
import play.api.i18n.{Lang, Messages}
import play.api.libs.json.JsString
import play.api.mvc.Call
import play.api.test.Helpers.*
import uk.gov.hmrc.vo.contact.frontend.FakeNavigator
import uk.gov.hmrc.vo.contact.frontend.connectors.FakeDataCacheConnector
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.{DataRequiredActionImpl, DataRetrievalAction, FakeDataRetrievalAction}
import uk.gov.hmrc.vo.contact.frontend.forms.EnquiryDateForm
import uk.gov.hmrc.vo.contact.frontend.identifiers.EnquiryDateId
import uk.gov.hmrc.vo.contact.frontend.models.{CacheMap, NormalMode}
import uk.gov.hmrc.vo.contact.frontend.utils.MessageControllerComponentsHelpers
import uk.gov.hmrc.vo.contact.frontend.views.html
import uk.gov.hmrc.vo.contact.frontend.views.html.enquiryDate as enquiry_date
import uk.gov.hmrc.vo.service.connectors.AuditService

import java.util.Locale

class EnquiryDateControllerSpec extends ControllerSpecBase:

  implicit val messagesEnglish: Messages = messagesApi.preferred(Seq(Lang(Locale.UK)))

  def enquiryDate: html.enquiryDate = inject[enquiry_date]
  def auditService: AuditService    = inject[AuditService]

  def onwardRoute: Call = routes.EnquiryDateController.onPageLoad

  def controller(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap) =
    EnquiryDateController(
      messagesApi,
      DataRequiredActionImpl(ec),
      dataRetrievalAction,
      auditService,
      FakeDataCacheConnector,
      FakeNavigator(desiredRoute = onwardRoute),
      enquiryDate,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  def viewAsString(form: Form[String] = EnquiryDateForm()): String =
    enquiryDate(form, EnquiryDateForm.beforeDate)(using getRequest, messages).toString()

  "EnquiryDateController Controller" should {

    "return OK and the correct view for a GET" in {
      val result = controller().onPageLoad(getRequest)

      status(result) shouldBe OK

      contentAsString(result) shouldBe viewAsString()
    }

    "populate the view correctly on a GET when the question has previously been answered" in {
      val validData       = Map(EnquiryDateId.toString -> JsString(EnquiryDateForm.options.head.value))
      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad(getRequest)

      contentAsString(result) shouldBe viewAsString(EnquiryDateForm().fill(EnquiryDateForm.options.head.value))
    }

    "redirect to the next page when valid data is submitted" in {
      val postRequest = getRequest.withMethod("POST")
        .withFormUrlEncodedBody(("value", EnquiryDateForm.options.head.value))
      val result      = controller().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(onwardRoute.url)
    }

    "return a Bad Request when invalid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", "not-a-date"))

      status(controller().onSubmit(NormalMode)(postRequest)) shouldBe BAD_REQUEST
    }
  }
