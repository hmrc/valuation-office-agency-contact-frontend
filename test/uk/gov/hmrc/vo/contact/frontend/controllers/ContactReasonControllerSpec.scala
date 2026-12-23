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
import play.api.mvc.Call
import play.api.test.Helpers.*
import uk.gov.hmrc.vo.contact.frontend.FakeNavigator
import uk.gov.hmrc.vo.contact.frontend.connectors.FakeDataCacheConnector
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.DataRetrievalAction
import uk.gov.hmrc.vo.contact.frontend.forms.ContactReasonForm
import uk.gov.hmrc.vo.contact.frontend.utils.MessageControllerComponentsHelpers
import uk.gov.hmrc.vo.contact.frontend.views.html
import uk.gov.hmrc.vo.contact.frontend.views.html.contactReason as contact_reason
import uk.gov.hmrc.vo.service.connectors.AuditService

class ContactReasonControllerSpec extends ControllerSpecBase:

  def contactReason: html.contactReason = inject[contact_reason]

  def onwardRoute: Call = routes.ContactReasonController.onPageLoad

  def auditService: AuditService = inject[AuditService]

  def controller(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap) =
    ContactReasonController(
      messagesApi,
      getClearCacheMap,
      dataRetrievalAction,
      auditService,
      FakeDataCacheConnector,
      FakeNavigator(desiredRoute = onwardRoute),
      contactReason,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  def viewAsString(form: Form[String] = ContactReasonForm.form): String = contactReason(form)(using getRequest, messages).toString()

  "ContactReason Controller" should {

    "return OK and the correct view for a GET" in {
      val result = controller().onPageLoad(getRequest)

      status(result) shouldBe OK

      contentAsString(result) shouldBe viewAsString()
    }

    "redirect to the next page when valid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("reason", ContactReasonForm.values.head))
      val result      = controller().onSubmit(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(onwardRoute.url)
    }

    "return a Bad Request when invalid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("reason", "invalid"))

      status(controller().onSubmit(postRequest)) shouldBe BAD_REQUEST
    }

    "redirect from old URL to new URL" in {
      val result = controller().redirect()(getRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(onwardRoute.url)
    }
  }
