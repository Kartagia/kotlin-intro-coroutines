package tasks

import contributors.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.*
import java.util.concurrent.ConcurrentHashMap

fun loadContributorsCallbacks(service: GitHubService, req: RequestData, updateResults: (List<User>) -> Unit) {
    service.getOrgReposCall(req.org).onResponse { responseRepos ->
        handleRepository(service, req, responseRepos, updateResults)
    }
}

/**
 * Process a repository results.
 *
 * @param repo The handled repository.
 * @param repoUsers The concurrent hash map containing users of repos.
 * @param responseUsers The handled response users.
 * @param updateResults The callback updating the results.
 */
fun processRepository(repo: Repo, repoUsers: ConcurrentHashMap<Repo, List<User>>, responseUsers: Response<List<User>>,
                      updateResults: (List<User>) -> Unit) {
    logUsers(repo, responseUsers)
    val users = responseUsers.bodyList()
    repoUsers[repo] = (repoUsers[repo] ?: emptyList()) + users
    updateResults(repoUsers.values.flatMap { it }.aggregate())
}

/**
 * Fetch and process repositories.
 *
 * @param service THe GitHub service for fetching repository users.
 * @param req The request data of the fetch repos request.
 * @param responseRepos The list of read repos.
 * @param updateResults The callback function updating the result data.
 */
fun handleRepository(service: GitHubService, req: RequestData, responseRepos: Response<List<Repo>>, updateResults: (List<User>) -> Unit) {
    logRepos(req, responseRepos)
    val repos = responseRepos.bodyList()
    val repoUsers = _root_ide_package_.java.util.concurrent.ConcurrentHashMap<Repo, List<User>>()
    for (repo in repos) {
        service.getRepoContributorsCall(req.org, repo.name).onResponse { responseUsers ->
            processRepository(repo, repoUsers, responseUsers, updateResults)
        }
    }
}

inline fun <T> Call<T>.onResponse(crossinline callback: (Response<T>) -> Unit) {
    enqueue(object : Callback<T> {
        override fun onResponse(call: Call<T>, response: Response<T>) {
            callback(response)
        }

        override fun onFailure(call: Call<T>, t: Throwable) {
            log.error("Call failed", t)
        }
    })
}
