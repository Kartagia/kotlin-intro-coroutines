package tasks

import ch.qos.logback.core.util.StringUtil
import contributors.*
import java.util.concurrent.CountDownLatch

suspend fun loadContributorsProgress(
    service: GitHubService,
    req: RequestData,
    updateResults: suspend (List<User>, completed: Boolean) -> Unit
) {
    val repos = service
        .getOrgRepos(req.org).also { logRepos(req, it) }
        .body() ?: emptyList()
    var allUsers = emptyList<User>()
    var allHandled = CountDownLatch(repos.size)
    repos.forEach { repo ->
        val users = service
            .getRepoContributors(req.org, repo.name)
            .also { logUsers(repo, it) }
            .bodyList().aggregate()
        log("${repo.name}: update user lists")
        allUsers = (allUsers + users).aggregate()
        updateResults(allUsers, false)
        allHandled.countDown()
    }
    allHandled.await();
    updateResults(allUsers, true)

}
