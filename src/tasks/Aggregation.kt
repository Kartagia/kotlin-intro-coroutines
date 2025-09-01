package tasks

import contributors.User

/*
TODO: Write aggregation code.

 In the initial list each user is present several times, once for each
 repository he or she contributed to.
 Merge duplications: each user should be present only once in the resulting list
 with the total value of contributions for all the repositories.
 Users should be sorted in a descending order by their contributions.

 The corresponding test can be found in test/tasks/AggregationKtTest.kt.
 You can use 'Navigate | Test' menu action (note the shortcut) to navigate to the test.
*/
fun List<User>.aggregate(): List<User> {
    /**
     * Comparator comparing users ordering in descending order of contributions.
     * - The users with same number of contributions are ordered by the login names.
     */
    val comparator : Comparator<in User> = Comparator(
        { a:User, b:User -> b.contributions.compareTo(a.contributions)
        }).thenComparing { a,b -> a.login.compareTo(b.login) }

    val userContributions = this.groupBy { it.login }.map {
        (login, group) -> User(login, group.sumOf {
            it.contributions
        })
    }
    val result = userContributions.fold(mutableListOf<User>(), {
        result, user ->
            val index = result.binarySearch(user, comparator)
            result.add(-1 - index, user)
            result
    })
    return result
}