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
import uk.gov.hmrc.vo.contact.frontend.connectors.DataCacheConnector
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.{DataRequiredActionImpl, DataRetrievalAction, FakeDataRetrievalAction}
import uk.gov.hmrc.vo.contact.frontend.forms.{CouncilTaxBusinessEnquiryForm, CouncilTaxSubcategoryForm}
import uk.gov.hmrc.vo.contact.frontend.identifiers.{BusinessRatesSubcategoryId, CouncilTaxBusinessEnquiryId}
import uk.gov.hmrc.vo.contact.frontend.models.{CacheMap, NormalMode}
import uk.gov.hmrc.vo.contact.frontend.utils.MessageControllerComponentsHelpers
import uk.gov.hmrc.vo.contact.frontend.views.html
import uk.gov.hmrc.vo.contact.frontend.views.html.{businessRatesNoNeedToPay as business_rates_no_need_to_pay, councilTaxBusinessEnquiry as council_tax_business_enquiry, propertySmallPartUsed as small_part_used}
import uk.gov.hmrc.vo.service.connectors.AuditService

import scala.concurrent.Future

class CouncilTaxBusinessControllerSpec extends ControllerSpecBase:

  val fakeDataCacheConnector: DataCacheConnector = mock[DataCacheConnector]

  def councilTaxBusinessEnquiry: html.councilTaxBusinessEnquiry = inject[council_tax_business_enquiry]
  def propertySmallPartUsed: html.propertySmallPartUsed         = inject[small_part_used]
  def businessRatesNoNeedToPay: html.businessRatesNoNeedToPay   = inject[business_rates_no_need_to_pay]
  def auditService: AuditService                                = inject[AuditService]

  def onwardRoute: Call = routes.DatePropertyChangedController.onPageLoad()

  when(fakeDataCacheConnector.save(any, any, any)(using any))
    .thenReturn(Future.successful(CacheMap("council_tax_business_uses", Map("council_tax_business_uses" -> JsString("bar")))))

  when(fakeDataCacheConnector.remove(anyString, anyString)).thenReturn(Future.successful(true))

  def controller(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap) =
    CouncilTaxBusinessController(
      messagesApi,
      auditService,
      fakeDataCacheConnector,
      FakeNavigator(desiredRoute = onwardRoute),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      councilTaxBusinessEnquiry,
      propertySmallPartUsed,
      businessRatesNoNeedToPay,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  def viewAsString(form: Form[String] = CouncilTaxBusinessEnquiryForm()): String = councilTaxBusinessEnquiry(
    form,
    routes.CouncilTaxSubcategoryController.onPageLoad(NormalMode).url
  )(using getRequest, messages).toString

  "CouncilTaxBusiness Controller" should {

    "return OK and the correct view for a GET" in {
      val result = controller().onPageLoad(NormalMode)(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe viewAsString()
    }

    "populate the view correctly on a GET when the question has previously been answered" in {
      val validData       = Map(CouncilTaxBusinessEnquiryId.toString -> JsString(CouncilTaxBusinessEnquiryForm.options.head.value))
      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad(NormalMode)(getRequest)

      contentAsString(result) shouldBe viewAsString(CouncilTaxBusinessEnquiryForm().fill(CouncilTaxBusinessEnquiryForm.options.head.value))
    }

    "redirect to the next page when valid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", CouncilTaxBusinessEnquiryForm.options.head.value))

      val result = controller().onEnquirySubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(onwardRoute.url)
    }

    "return a Bad Request and errors when invalid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", "invalid value"))
      val boundForm   = CouncilTaxBusinessEnquiryForm().bind(Map("value" -> "invalid value"))

      val result = controller().onEnquirySubmit(NormalMode)(postRequest)

      status(result)          shouldBe BAD_REQUEST
      contentAsString(result) shouldBe viewAsString(boundForm)
    }

    "redirect to Session Expired for a GET if no existing data is found" in {
      val result = controller(dontGetAnyData).onPageLoad(NormalMode)(getRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
    }

    "redirect to Session Expired for a POST if no existing data is found" in {
      val postRequest = getRequest.withFormUrlEncodedBody(("value", CouncilTaxSubcategoryForm.options.head.value))
      val result      = controller(dontGetAnyData).onEnquirySubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
    }

    "return OK and the small part of the property is used for business page for GET" in {
      val result = controller().onSmallPartUsedPageLoad(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe propertySmallPartUsed()(using getRequest, messages).toString
    }

    "return OK and the small part of the property is used for business rates page for GET" in {
      val result = controller().onSmallPartUsedBusinessRatesPageLoad()(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe businessRatesNoNeedToPay()(using getRequest, messages).toString
    }

    "link back to the business rates subcategory page when it was selected" in {
      val answers = FakeDataRetrievalAction(Some(CacheMap(
        cacheMapId,
        Map(
          BusinessRatesSubcategoryId.toString -> JsString("business_rates_from_home")
        )
      )))

      val result = controller(answers).onPageLoad(NormalMode)(getRequest)

      status(result) shouldBe OK
    }
  }
