# Actor: ${firstName} ${lastName}

# Movies

<#list movies as movie>
- ${movie.title} (${movie.year?string("0")})
</#list>