package com.calore.tracker.ui.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calore.tracker.data.household.HouseholdRepository
import com.calore.tracker.data.household.HouseholdState
import com.calore.tracker.data.household.HouseholdSync
import com.calore.tracker.data.household.SyncStatus
import com.calore.tracker.data.prefs.AppPrefs
import com.calore.tracker.data.prefs.TakenFirst
import com.calore.tracker.data.repository.CookingRepository
import com.calore.tracker.domain.BoxView
import com.calore.tracker.domain.household.HouseholdInvite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HouseholdUiState(
    val loaded: Boolean = false,
    val household: HouseholdState = HouseholdState.None,
    val status: SyncStatus = SyncStatus(),
    val waiting: Int = 0,
    val hubMode: Boolean = false,
    val sharesTargets: Boolean = false,
    /** A22: boxes this phone took after someone else had, with the question "Did you eat a different box?". */
    val takenFirst: List<TakenBox> = emptyList(),
)

/** A box someone ([name], null when unknown) had taken before this phone did. */
data class TakenBox(val taken: TakenFirst, val code: String, val name: String?)

/** The household screen (M11.2, M11.5): create, show the code, confirm and remove phones, hub mode, leave. */
class HouseholdViewModel(
    private val household: HouseholdRepository,
    private val sync: HouseholdSync,
    private val appPrefs: AppPrefs,
    private val cooking: CookingRepository,
    private val setHubService: (Boolean) -> Unit,
) : ViewModel() {

    private val hubMode = MutableStateFlow(household.hubMode)

    /** The code to show (the host's), or null when hidden. */
    private val shownInvite = MutableStateFlow<HouseholdInvite?>(null)
    val invite: StateFlow<HouseholdInvite?> = shownInvite.asStateFlow()

    private val takenFirst = appPrefs.settings.map { it.takenFirst }.distinctUntilChanged().map { set ->
        set.sortedBy { it.boxId }.map { it to (cooking.boxCode(it.boxId) ?: "?") }
    }

    val uiState: StateFlow<HouseholdUiState> = combine(household.state, sync.status, household.waitingChanges, hubMode, takenFirst) { state, status, waiting, hub, taken ->
        val names = (state as? HouseholdState.In)?.devices.orEmpty().associate { it.id to it.memberName.takeIf(String::isNotBlank) }
        HouseholdUiState(
            loaded = true,
            household = state,
            status = status,
            waiting = waiting,
            hubMode = hub && state is HouseholdState.In && state.isHub,
            sharesTargets = (state as? HouseholdState.In)?.me?.sharesTargets == true,
            takenFirst = taken.map { (box, code) -> TakenBox(box, code, names[box.earlierDevice]) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HouseholdUiState())

    /** The boxes to pick from for "Pick another box". */
    val boxes: StateFlow<List<BoxView>> = cooking.activeBoxes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** "Keep it": the diary entry stays as it is. */
    fun keep(box: TakenFirst) {
        viewModelScope.launch { appPrefs.answeredTakenFirst(box) }
    }

    /** "Pick another box": the diary entry moves to [instead]. */
    fun ateInstead(box: TakenFirst, instead: BoxView) {
        viewModelScope.launch {
            cooking.ateInstead(box.boxId, instead)
            appPrefs.answeredTakenFirst(box)
        }
    }

    /** Creates the household and starts hub mode; the explanation was shown first (M11.5). */
    fun create(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            shownInvite.value = household.create(name)
            setHubMode(true)
        }
    }

    fun setHubMode(on: Boolean) {
        household.hubMode = on
        hubMode.value = on
        setHubService(on)
    }

    fun showCode() {
        viewModelScope.launch { shownInvite.value = household.invite() }
    }

    fun hideCode() {
        shownInvite.value = null
    }

    fun approve(deviceId: String) {
        viewModelScope.launch { household.approve(deviceId) }
    }

    /** Removes a phone and shows the new code for the others. */
    fun remove(deviceId: String) {
        viewModelScope.launch { shownInvite.value = household.remove(deviceId) }
    }

    fun handOver(deviceId: String) {
        viewModelScope.launch { household.handOver(deviceId) }
    }

    fun setSharesTargets(on: Boolean) {
        viewModelScope.launch { household.setSharesTargets(on) }
    }

    fun syncNow() {
        viewModelScope.launch { sync.syncNow() }
    }

    fun leave() {
        viewModelScope.launch {
            setHubMode(false)
            household.leave()
        }
    }
}
