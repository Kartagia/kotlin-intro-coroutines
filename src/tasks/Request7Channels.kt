package tasks

import contributors.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.CountDownLatch

suspend fun loadContributorsChannels(
    service: GitHubService,
    req: RequestData,
    updateResults: suspend (List<User>, completed: Boolean) -> Unit
) {
    coroutineScope {

        val repoCountChannel = Channel<Int>()
        val completedChannel = Channel<Pair<List<User>, Boolean>>()

        var totalCalculator = launch {
            log("Waiting to receive repo count")
            val repoCount = repoCountChannel.receive()
            log("Received repo count $repoCount")
            val countDownLatch = CountDownLatch(repoCount)
            var allUsers: List<User> = emptyList()

            // Create a coroutine to receive the results from the repos.
            log("Launching total calculator consumers for $repoCount repos")
            for (i in (1..repoCount)) {
                launch(Dispatchers.Default) {
                    var users: List<User> = emptyList()
                    var done: Boolean = false
                    while (!done) {
                        val received = completedChannel.receive()
                        users = received.first
                        allUsers = (allUsers + users).aggregate()
                        done = received.second
                    }
                    updateResults(allUsers, false)
                    countDownLatch.countDown()
                }
                log("Launched wait for repo #$i")
            }

            // Waiting for all repos handled.
            countDownLatch.await()
            updateResults(allUsers, true)
        }


        launch {
            // Setting up the suppliers
            log("Launching repo contribution suppliers")
            val repos = (service.getOrgRepos(req.org).also { logRepos(req, it) }
                .body() ?: emptyList())
            log("Sending repo count ${repos.size}")
            repoCountChannel.send(repos.size)
            repoCountChannel.close()
            repos.map { repo ->
                launch {
                    log("Launching repo ${repo.name} contributions supplier")
                    val users = service
                        .getRepoContributors(req.org, repo.name)
                        .also { logUsers(repo, it) }
                        .bodyList().aggregate()

                    log("${repo.name}: update user lists")
                    log("Sending total contributions of repo ${repo.name}")
                    completedChannel.send(users to true)
                    log("Completed repo ${repo.name} contributions supplier")
                }
            }


        }
        totalCalculator.join()
        completedChannel.close()
    }
}
