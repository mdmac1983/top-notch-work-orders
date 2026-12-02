package com.topnotchlock.workorder

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.topnotchlock.workorder.data.Company
import com.topnotchlock.workorder.data.CompanyRepository
import com.topnotchlock.workorder.ui.components.previousNumber
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CompanyProfilesTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun freshInstall_seedsTheThreeBuiltInProfiles() {
        val repo = CompanyRepository(context)
        val all = repo.listCompanies()
        assertEquals(
            listOf("The Top Notch Lock", "Top Notch Lock LLC", "Done Right Locksmith LLC"),
            all.map { it.name }
        )
        assertEquals(listOf("14425 Falcon Head Blvd", "Building E Suite 100", "Austin TX 78378"), all[0].addressLines)
        assertEquals(listOf("4435 E Chandler Blvd", "Phoenix AZ 85048"), all[1].addressLines)
        assertEquals(listOf("1617 Park Place Ave", "Suite 110", "Fort Worth TX 76110"), all[2].addressLines)
        assertEquals(Company.TNL_AUSTIN_ID, repo.defaultCompanyId())
    }

    @Test
    fun upgradeFrom17_keepsExistingCompaniesAndDefault_andAddsProfilesOnce() {
        // What v1.7 left behind: the original company plus one the user added, no address field.
        val old = JSONArray()
            .put(Company("top_notch_lock", "TOP NOTCH LOCK", "(800)-381-7033").toJson().apply { remove("address") })
            .put(Company("acme_keys", "Acme Keys", "555-0101", logoPath = "/data/logos/acme.png", watermark = false).toJson().apply { remove("address") })
        context.getSharedPreferences("companies", Context.MODE_PRIVATE).edit()
            .putString("list", old.toString())
            .putString("default_id", "acme_keys")
            .commit()

        val repo = CompanyRepository(context)
        val all = repo.listCompanies()
        assertEquals(
            listOf("top_notch_lock", "acme_keys", Company.TNL_AUSTIN_ID, Company.TNL_PHOENIX_ID, Company.DONE_RIGHT_ID),
            all.map { it.id }
        )
        assertEquals("acme_keys", repo.defaultCompanyId())
        val acme = all[1]
        assertEquals("/data/logos/acme.png", acme.logoPath)
        assertFalse(acme.watermark)
        assertEquals("", acme.address)

        // Deleting a built-in profile sticks: it is not re-added on the next launch.
        repo.delete(Company.DONE_RIGHT_ID)
        assertEquals(4, CompanyRepository(context).listCompanies().size)
    }

    @Test
    fun editingAProfile_keepsItsPlaceInTheList() {
        val repo = CompanyRepository(context)
        val phoenix = repo.getCompany(Company.TNL_PHOENIX_ID)!!
        repo.addOrUpdate(phoenix.copy(phone = "555-0199"))
        assertEquals(Company.TNL_PHOENIX_ID, repo.listCompanies()[1].id)
        assertEquals("555-0199", repo.listCompanies()[1].phone)
    }

    @Test
    fun topNotchProfilesUseTheBundledLogo_doneRightDoesNot() {
        val repo = CompanyRepository(context)
        assertTrue(repo.getCompany(Company.TNL_AUSTIN_ID)!!.isTopNotch)
        assertTrue(repo.getCompany(Company.TNL_PHOENIX_ID)!!.isTopNotch)
        assertFalse(repo.getCompany(Company.DONE_RIGHT_ID)!!.isTopNotch)
    }

    @Test
    fun odometerStartsFromThePreviousNumber() {
        assertEquals("TNL-1041", previousNumber("TNL-1042"))
        assertEquals("TNL-0999", previousNumber("TNL-1000"))
        assertEquals("ABC", previousNumber("ABC"))
        assertEquals("7", previousNumber("8"))
    }
}
