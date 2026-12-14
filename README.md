# jakartaee-10-tck-runners

Payara runners for the standalone Jakarta EE TCKs.
See individual module READMEs for details, but general usage is:

`mvn clean verify -Dpayara.version=${payaraVersion} -Ppayara-server-managed -pl . -pl tck-download -pl tck-download/${tckToRun} -pl ${tckToRun}`

## Payara Micro

To run against Payara Micro, use the `payara-micro-managed` profile instead:

`mvn clean verify -Dpayara.version=${payaraVersion} -Ppayara-micro-managed -pl . -pl tck-download -pl tck-download/${tckToRun} -pl ${tckToRun}`

### Killing leftover Payara Micro processes

A failed or aborted run can leave Payara Micro processes running. These keep ports (e.g. 8080) bound and break
later runs, particularly when using `-fae`. The `payara-micro-managed` profile can kill them in the `pre-clean`
phase. This is disabled by default; enable it with `-DskipKillZombies=false` (the `clean` phase must be part of the build):

`mvn clean verify -fae -Dpayara.version=${payaraVersion} -Ppayara-micro-managed -DskipKillZombies=false`

Only processes launched with this build's Micro jar (`-jar <repo>/target/payara-micro-${payaraVersion}.jar`) are
killed, so Payara Micro instances belonging to other builds on the same machine are left alone. This uses `pkill`,
so it is only available on Linux and macOS.
