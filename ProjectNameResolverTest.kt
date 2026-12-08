package uz.pdf.studio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.pdf.studio.domain.ProjectNameResolver

class ProjectNameResolverTest {

    @Test
    fun uniqueName_returnsOriginalWhenNotTaken() {
        val result = ProjectNameResolver.resolveUniqueName("Fizika", listOf("Matematika", "Tarix"))
        assertEquals("Fizika", result.finalName)
        assertFalse(result.wasRenamed)
    }

    @Test
    fun duplicateName_autoIncrementsSequentially() {
        val existing = listOf("fizika", "Fizika1", "Kimyo")
        val result = ProjectNameResolver.resolveUniqueName("  Fizika  ", existing)
        assertEquals("Fizika2", result.finalName)
        assertTrue(result.wasRenamed)
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankName_throwsValidationError() {
        ProjectNameResolver.resolveUniqueName("   ", emptyList())
    }
}
