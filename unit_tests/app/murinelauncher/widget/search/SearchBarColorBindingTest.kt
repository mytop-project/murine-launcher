package app.murinelauncher.widget.search

import org.junit.Assert.assertEquals
import org.junit.Test

/** Exactly the subscription owner used by MurineSearchBarView's attach/detach callbacks. */
class SearchBarColorBindingTest {
    @Test fun fallbackWhenThereIsNoHost() {
        val values = mutableListOf<String>()
        val binding = SearchBarColorBinding<String>(values::add, { values += "native" })
        var retired: ((String) -> Unit)? = null
        binding.attach { observer ->
            retired = observer
            null
        }
        retired?.invoke("not subscribed")
        binding.detach()
        assertEquals(listOf("native"), values)
    }

    @Test fun updatesOnlyTheCurrentAttachmentAndClosesExactlyOnce() {
        val values = mutableListOf<String>()
        val callbacks = mutableListOf<(String) -> Unit>()
        var closes = 0
        val binding = SearchBarColorBinding<String>(values::add, { values += "native" })
        fun observe(callback: (String) -> Unit): AutoCloseable {
            callbacks += callback
            callback("initial")
            return AutoCloseable {
                closes++
                callback("retiring")
            }
        }
        binding.attach(::observe)
        callbacks.single()("current")
        binding.detach()
        callbacks.single()("late")
        binding.detach()
        assertEquals(1, closes)
        binding.attach(::observe)
        callbacks.first()("old")
        callbacks.last()("new")
        binding.attach { null }
        callbacks.last()("old-again")
        assertEquals(2, closes)
        assertEquals(listOf("initial", "current", "initial", "new", "native"), values)
    }

    @Test fun synchronousDeliveryCanDetachBeforeSubscriptionReturns() {
        val values = mutableListOf<String>()
        lateinit var binding: SearchBarColorBinding<String>
        var closes = 0
        binding = SearchBarColorBinding({ value -> values += value; binding.detach() }, { values += "native" })
        binding.attach { callback ->
            callback("initial")
            AutoCloseable { closes++; callback("retiring") }
        }
        assertEquals(1, closes)
        binding.detach()
        assertEquals(1, closes)
        assertEquals(listOf("initial"), values)
    }
}
