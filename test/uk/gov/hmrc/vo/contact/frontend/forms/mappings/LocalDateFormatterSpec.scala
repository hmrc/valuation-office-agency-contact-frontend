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

package uk.gov.hmrc.vo.contact.frontend.forms.mappings

import play.api.data.FormError
import uk.gov.hmrc.vo.unit.test.BaseSpec

import java.time.LocalDate

class LocalDateFormatterSpec extends BaseSpec:

  val keyValue                  = "value"
  val formatter                 = LocalDateFormatter(keyValue)
  val inputDay: String          = s"$keyValue-day"
  val inputMonth: String        = s"$keyValue-month"
  val inputYear: String         = s"$keyValue-year"
  val year: String              = s"$keyValue.year"
  val month: String             = s"$keyValue.month"
  val day: String               = s"$keyValue.day"
  val invalidDate: String       = s"$keyValue.error.invalidDate"
  val dayMonthRequired: String  = s"$keyValue.error.mandatory.dayMonth"
  val dayYearRequired: String   = s"$keyValue.error.mandatory.dayYear"
  val monthYearRequired: String = s"$keyValue.error.mandatory.monthYear"
  val dayRequired: String       = s"$keyValue.error.mandatory.day"
  val monthRequired: String     = s"$keyValue.error.mandatory.month"
  val yearRequired: String      = s"$keyValue.error.mandatory.year"
  val yearRange: String         = s"$keyValue.error.year.range"
  val dayRange: String          = s"$keyValue.error.day.range"
  val dayNumber: String         = s"$keyValue.error.day.number"
  val monthRange: String        = s"$keyValue.error.month.range"
  val monthNumber: String       = s"$keyValue.error.month.number"
  val yearNumber: String        = s"$keyValue.error.year.number"

  "LocalDateFormatter" should {
    "returns None when all fields are empty" in {
      formatter.bind(keyValue, Map.empty).toOption.get shouldBe None
    }

    "returns the list of FormErrors with correct message when day and month are empty" in {
      formatter.bind(keyValue, Map(inputYear -> "2021")).swap.toOption.get shouldBe
        List(FormError(keyValue, dayMonthRequired), FormError(keyValue, day), FormError(keyValue, month))
    }

    "returns the list of FormErrors with correct message when day and year are empty" in {
      formatter.bind(keyValue, Map(inputMonth -> "12")).swap.toOption.get shouldBe
        List(FormError(keyValue, dayYearRequired), FormError(keyValue, day), FormError(keyValue, year))
    }

    "returns the list of FormErrors with correct message when month and year are empty" in {
      formatter.bind(keyValue, Map(inputDay -> "1")).swap.toOption.get shouldBe
        List(FormError(keyValue, monthYearRequired), FormError(keyValue, month), FormError(keyValue, year))
    }

    "returns the list of FormErrors with correct message when day is empty" in {
      formatter.bind(keyValue, Map(inputMonth -> "1", inputYear -> "2021")).swap.toOption.get shouldBe
        List(FormError(keyValue, dayRequired), FormError(keyValue, day))
    }

    "returns the list of FormErrors with correct message when month is empty" in {
      formatter.bind(keyValue, Map(inputDay -> "1", inputYear -> "2021")).swap.toOption.get shouldBe
        List(FormError(keyValue, monthRequired), FormError(keyValue, month))
    }

    "returns the list of FormErrors with correct message when year is empty" in {
      formatter.bind(keyValue, Map(inputDay -> "1", inputMonth -> "12")).swap.toOption.get shouldBe
        List(FormError(keyValue, yearRequired), FormError(keyValue, year))
    }

    "returns the list of FormErrors with correct message when day is greater then 31" in {
      formatter.bind(keyValue, Map(inputDay -> "32", inputMonth -> "01", inputYear -> "2021")).swap.toOption.get shouldBe
        List(FormError(keyValue, dayRange), FormError(keyValue, day))
    }

    "returns the list of FormErrors with correct message when day is equal to 0" in {
      formatter.bind(keyValue, Map(inputDay -> "0", inputMonth -> "01", inputYear -> "2021")).swap.toOption.get shouldBe
        List(FormError(keyValue, dayRange), FormError(keyValue, day))
    }

    "returns the list of FormErrors with correct message when day is not number" in {
      formatter.bind(keyValue, Map(inputDay -> "e", inputMonth -> "01", inputYear -> "2021")).swap.toOption.get shouldBe
        List(FormError(keyValue, dayNumber), FormError(keyValue, day))
    }

    "returns the list of FormErrors with correct message when month is greater then 12" in {
      formatter.bind(keyValue, Map(inputDay -> "1", inputMonth -> "13", inputYear -> "2020")).swap.toOption.get shouldBe
        List(FormError(keyValue, monthRange), FormError(keyValue, month))
    }

    "returns the list of FormErrors with correct message when month is equal to 0" in {
      formatter.bind(keyValue, Map(inputDay -> "1", inputMonth -> "0", inputYear -> "2020")).swap.toOption.get shouldBe
        List(FormError(keyValue, monthRange), FormError(keyValue, month))
    }

    "returns the list of FormErrors with correct message when month is not number" in {
      formatter.bind(keyValue, Map(inputDay -> "1", inputMonth -> "e", inputYear -> "2020")).swap.toOption.get shouldBe
        List(FormError(keyValue, monthNumber), FormError(keyValue, month))
    }

    "returns the list of FormErrors with correct message when year is less then 1900" in {
      formatter.bind(keyValue, Map(inputDay -> "1", inputMonth -> "12", inputYear -> "1890")).swap.toOption.get shouldBe
        List(FormError(keyValue, yearRange), FormError(keyValue, year))
    }

    "returns the list of FormErrors with correct message when year is not number" in {
      formatter.bind(keyValue, Map(inputDay -> "1", inputMonth -> "12", inputYear -> "yyyy")).swap.toOption.get shouldBe
        List(FormError(keyValue, yearNumber), FormError(keyValue, year))
    }

    "returns the list of FormErrors with correct message when the date is invalid" in {
      formatter.bind(keyValue, Map(inputDay -> "31", inputMonth -> "02", inputYear -> "2021")).swap.toOption.get shouldBe
        List(FormError(keyValue, invalidDate), FormError(keyValue, day), FormError(keyValue, month), FormError(keyValue, year))
    }

    "returns the correct Local date when the date is correct" in {
      formatter.bind(keyValue, Map(inputDay -> "4", inputMonth -> "01", inputYear -> "2020")).toOption.get shouldBe
        Some(LocalDate.of(2020, 1, 4))
    }

    "accepts the earliest valid year" in {
      formatter.bind(keyValue, Map(inputDay -> "1", inputMonth -> "01", inputYear -> "1900")).toOption.get shouldBe
        Some(LocalDate.of(1900, 1, 1))
    }

    "returns a year range error when the date is before the earliest effective date" in {
      val date = LocalDate.of(1900, 1, 1).minusDays(1)

      formatter.bind(
        keyValue,
        Map(inputDay -> date.getDayOfMonth.toString, inputMonth -> date.getMonthValue.toString, inputYear -> date.getYear.toString)
      ).swap.toOption.get shouldBe List(FormError(keyValue, yearRange), FormError(keyValue, year))
    }

    "returns date variables when the unbind func is called" in {
      formatter.unbind(keyValue, Some(LocalDate.of(2020, 1, 4))) shouldBe
        Map(inputDay -> "4", inputMonth -> "1", inputYear -> "2020")
    }
  }
