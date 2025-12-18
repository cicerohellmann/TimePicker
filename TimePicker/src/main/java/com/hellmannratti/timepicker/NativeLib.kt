package com.hellmannratti.timepicker

class NativeLib {

    /**
     * A native method that is implemented by the 'timepicker' native library,
     * which is packaged with this application.
     */
    external fun stringFromJNI(): String

    companion object {
        // Used to load the 'timepicker' library on application startup.
        init {
            System.loadLibrary("timepicker")
        }
    }
}