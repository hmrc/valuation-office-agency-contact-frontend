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

package uk.gov.hmrc.vo.contact.frontend.forms

import play.api.data.FormError
import uk.gov.hmrc.vo.unit.test.BaseAppSpec

class EnquiryDateFormSpec extends BaseAppSpec:

  private val form = EnquiryDateForm()

  "EnquiryDateForm" should {
    "bind and unbind each supported option" in
      EnquiryDateForm.options.foreach { option =>
        form.bind(Map("value" -> option.value)).get shouldBe option.value
        form.fill(option.value).data                shouldBe Map("value" -> option.value)
      }

    "include the cutoff date when the value is missing" in {
      val errors = form.bind(Map.empty[String, String]).errors

      errors                should have size 1
      errors.head.key     shouldBe "value"
      errors.head.message shouldBe "error.enquiryDate.required"
      errors.head.args      should have size 1
    }

    "reject an unsupported option" in {
      form.bind(Map("value" -> "invalid value")).errors shouldBe Seq(FormError("value", "error.unknown"))
    }
  }
