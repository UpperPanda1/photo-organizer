import sys
p = 'app/src/test/kotlin/org/rafee_m/photo/ResultsViewModelTest.kt'
s = open(p).read()
old = '''        vm.rescan()
        vm.waitFor { it is ResultsState.Scanning }
        vm.stop()
        vm.waitFor { it is ResultsState.Stopped }
'''
new = '''        vm.rescan()
        println("PROBE after rescan: ${vm.state.value} on ${Thread.currentThread().name}")
        try { vm.waitFor { it is ResultsState.Scanning } } catch (e: Throwable) { println("PROBE no Scanning: ${vm.state.value}"); throw e }
        vm.stop()
        println("PROBE after stop: ${vm.state.value}")
        try { vm.waitFor { it is ResultsState.Stopped } } catch (e: Throwable) { println("PROBE no Stopped: ${vm.state.value}"); throw e }
'''
assert s.count(old) == 1
open(p, 'w').write(s.replace(old, new))
