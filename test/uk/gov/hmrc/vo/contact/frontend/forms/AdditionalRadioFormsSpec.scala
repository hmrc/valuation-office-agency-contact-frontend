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

import play.api.data.Form
import uk.gov.hmrc.vo.contact.frontend.utils.RadioOption

class AdditionalRadioFormsSpec extends FormSpec:

  private val forms: Seq[(String, Form[String], Seq[RadioOption], String)] = Seq(
    ("Annexe self-contained", AnnexeSelfContainedForm(), AnnexeSelfContainedForm.options, "annexeSelfContainedEnquiry.form.error"),
    ("Business rates property", BusinessRatesPropertyForm(), BusinessRatesPropertyForm.options, "error.businessRatesPropertyEnquiry.required"),
    ("Business rates self-catering", BusinessRatesSelfCateringForm(), BusinessRatesSelfCateringForm.options, "error.businessRatesSelfCatering.required"),
    ("Council tax business enquiry", CouncilTaxBusinessEnquiryForm(), CouncilTaxBusinessEnquiryForm.options, "councilTaxBusinessEnquiry.form.error"),
    ("Existing enquiry category", ExistingEnquiryCategoryForm(), ExistingEnquiryCategoryForm.options, "error.existingEnquiryCategory.required"),
    ("Fair rent enquiry", FairRentEnquiryForm(), FairRentEnquiryForm.options, "error.fairRents.required"),
    ("Property England actual lets", PropertyEnglandActualLetsForm(), PropertyEnglandActualLetsForm.options, "error.propertyEnglandActualLets.required"),
    (
      "Property England available lets",
      PropertyEnglandAvailableLetsForm(),
      PropertyEnglandAvailableLetsForm.options,
      "error.propertyEnglandAvailableLets.required"
    ),
    ("Property Wales actual lets", PropertyWalesActualLetsForm(), PropertyWalesActualLetsForm.options, "error.propertyWalesActualLets.required"),
    ("Property Wales available lets", PropertyWalesAvailableLetsForm(), PropertyWalesAvailableLetsForm.options, "error.propertyWalesAvailableLets.required")
  )

  "Radio forms" should {
    for ((name, form, options, requiredError) <- forms) {
      s"$name should bind its options and unbind values" in
        options.foreach { option =>
          form.bind(Map("value" -> option.value)).get shouldBe option.value
          form.fill(option.value).data                shouldBe Map("value" -> option.value)
        }

      s"$name should reject a missing value" in
        checkForError(form, emptyForm, error("value", requiredError))

      s"$name should reject an unknown value" in
        checkForError(form, Map("value" -> "invalid value"), error("value", "error.unknown"))
    }
  }
