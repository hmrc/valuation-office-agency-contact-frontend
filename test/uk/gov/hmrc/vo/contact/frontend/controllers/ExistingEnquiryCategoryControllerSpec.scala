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
import uk.gov.hmrc.vo.contact.frontend.connectors.{DataCacheConnector, FakeDataCacheConnector}
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.*
import uk.gov.hmrc.vo.contact.frontend.forms.{ContactReasonForm, ExistingEnquiryCategoryForm}
import uk.gov.hmrc.vo.contact.frontend.identifiers.{ContactReasonId, ExistingEnquiryCategoryId}
import uk.gov.hmrc.vo.contact.frontend.models.{CacheMap, NormalMode}
import uk.gov.hmrc.vo.contact.frontend.utils.MessageControllerComponentsHelpers
import uk.gov.hmrc.vo.contact.frontend.views.html
import uk.gov.hmrc.vo.contact.frontend.views.html.existingEnquiryCategory as existing_enquiry_category
import uk.gov.hmrc.vo.service.connectors.AuditService

class ExistingEnquiryCategoryControllerSpec extends ControllerSpecBase:

  def existingEnquiryCategory: html.existingEnquiryCategory = inject[existing_enquiry_category]
  def auditService: AuditService                            = inject[AuditService]

  def contactReasonRoute: Call = routes.ContactReasonController.onPageLoad
  def enquiryDateRoute: Call   = routes.EnquiryDateController.onPageLoad

  def controller(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap, connector: DataCacheConnector = FakeDataCacheConnector) =
    ExistingEnquiryCategoryController(
      messagesApi,
      auditService,
      connector,
      FakeNavigator(desiredRoute = contactReasonRoute),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      existingEnquiryCategory,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  def viewAsString(form: Form[String] = ExistingEnquiryCategoryForm()): String =
    existingEnquiryCategory(form)(using getRequest, messages).toString

  def viewAsStringEnquiryDate(form: Form[String] = ExistingEnquiryCategoryForm()): String =
    existingEnquiryCategory(form)(using getRequest, messages).toString

  "ExistingEnquiryCategory Controller" should {

    "return OK and the correct view for a GET when the contact reason is new_enquiry" in {
      val contactReason = "new_enquiry"

      val validData = Map(ContactReasonId.toString -> JsString(contactReason))

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe viewAsString()
    }

    "return OK and the correct view for a GET when the contact reason is more_details" in {
      val contactReason = "more_details"

      val validData = Map(ContactReasonId.toString -> JsString(contactReason))

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe viewAsString()
    }

    "return OK and the correct view for a GET when the contact reason is update_existing" in {
      val contactReason = "update_existing"

      val validData = Map(ContactReasonId.toString -> JsString(contactReason))

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe viewAsStringEnquiryDate()
    }

    "return a runtime exception when the contact reason is empty" in {
      val contactReason = ""

      val validData = Map(ContactReasonId.toString -> JsString(contactReason))

      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      intercept[RuntimeException] {
        val result = controller(getRelevantData).onPageLoad(getRequest)

        status(result)          shouldBe OK
        contentAsString(result) shouldBe viewAsStringEnquiryDate()
      }
    }

    "populate the view correctly on a GET when the question has previously been answered" in {
      val validData       = Map(
        ContactReasonId.toString           -> JsString(ContactReasonForm.values.head),
        ExistingEnquiryCategoryId.toString -> JsString(ExistingEnquiryCategoryForm.options.head.value)
      )
      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad(getRequest)

      contentAsString(result) shouldBe viewAsString(ExistingEnquiryCategoryForm().fill(ExistingEnquiryCategoryForm.options.head.value))
    }

    "redirect to the next page when valid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", "council_tax"))

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(contactReasonRoute.url)
    }

    "redirect to the next page when valid data is submitted with business_rates" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", "business_rates"))

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(contactReasonRoute.url)
    }

    "redirect to the next page when valid data is submitted with housing_benefit" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", "housing_benefit"))

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(contactReasonRoute.url)
    }

    "redirect to the next page when valid data is submitted with fair_rent" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", "fair_rent"))

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(contactReasonRoute.url)
    }

    "redirect to the next page when valid data is submitted with other" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", "other"))

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(contactReasonRoute.url)
    }

    "return a Bad Request when invalid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", "invalid"))

      status(controller().onSubmit(NormalMode)(postRequest)) shouldBe BAD_REQUEST
    }

    "redirect to the enquiry category page from the legacy route" in {
      val result = controller().redirect()(getRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.EnquiryCategoryController.onPageLoad(NormalMode).url)
    }

    "ignore an unknown subcategory when saving" in {
      val connector = mock[DataCacheConnector]

      whenReady(controller(connector = connector).saveSubCategoryInCache("unknown", cacheMapId)) { result =>
        result shouldBe (())
      }
      verifyNoInteractions(connector)
    }
  }
