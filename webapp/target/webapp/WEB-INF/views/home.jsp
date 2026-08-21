 <%@ taglib prefix="c" uri="http://java.sun.com/jstl/core_rt" %>
 <%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<!doctype html>
<html>

<head>
    <link rel="icon" type="image/x-icon" href="<c:url value="/assets/images/logo.png"/>">
    
    <!-- Bootstrap -->
    <link rel="stylesheet" href="<c:url value='/assets/bootstrap/css/bootstrap.css'/>">

    <link rel="stylesheet" href="<c:url value='/assets/css/components.css'/>">
</head>

<body>
    <header>
        HEADER
    </header>

    <main>
        MAIN

        <ui:alert title="ERROR" text="Ocurrio un error" id="exampleAlert" show="true"/>
      
        <img alt="elephant in the room" src="<c:url value='/assets/images/elephant.webp'/>"></img>
    </main>

    <footer>
        FOOTER
    </footer>

    <script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>

</body>
</html>
