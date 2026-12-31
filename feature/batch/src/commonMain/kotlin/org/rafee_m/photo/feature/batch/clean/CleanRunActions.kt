package org.rafee_m.photo.feature.batch.clean

/** [onRest]: back to the screen with the photos that were not done. */
class CleanRunActions(val onStop: () -> Unit, val onRest: () -> Unit, val onClose: () -> Unit)
