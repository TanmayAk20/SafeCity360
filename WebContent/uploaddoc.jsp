<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Upload Document | SafeCity360</title>

    <link rel="stylesheet" href="css/bootstrap.css">
    <link rel="stylesheet" href="css/fontawesome-all.css">
    <link href="https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;600;700&display=swap" rel="stylesheet">

    <style>
        * { box-sizing: border-box; }
        body {
            margin: 0;
            font-family: 'Poppins', sans-serif;
            background: linear-gradient(120deg, #eef2ff, #f8fafc);
        }
        #sidebar {
            width: 260px;
            height: 100vh;
            position: fixed;
            top: 0;
            left: 0;
            background: linear-gradient(180deg, #1e3a8a, #0f172a);
            color: #fff;
            padding-top: 20px;
        }
        .sidebar-header {
            text-align: center;
            font-size: 22px;
            font-weight: 600;
            padding: 15px 0;
        }
        .sidebar-header span {
            font-size: 12px;
            display: block;
            opacity: 0.7;
        }
        #sidebar ul {
            list-style: none;
            padding: 0;
            margin-top: 20px;
        }
        #sidebar ul li { padding: 14px 25px; }
        #sidebar ul li a {
            color: #dbeafe;
            text-decoration: none;
            font-size: 15px;
            display: flex;
            align-items: center;
            gap: 12px;
        }
        #sidebar ul li:hover, #sidebar ul li.active {
            background: rgba(255, 255, 255, 0.12);
        }
        .navbar-custom {
            margin-left: 260px;
            height: 65px;
            background: rgba(255, 255, 255, 0.9);
            border-bottom: 1px solid #e5e7eb;
            display: flex;
            align-items: center;
            justify-content: space-between;
            padding: 0 25px;
        }
        #content {
            margin-left: 260px;
            padding: 30px;
        }
        .form-card {
            max-width: 720px;
            margin: 0 auto;
            background: #ffffff;
            border-radius: 14px;
            padding: 32px;
            box-shadow: 0 10px 28px rgba(0, 0, 0, 0.08);
        }
        .page-title {
            font-size: 24px;
            font-weight: 600;
            margin-bottom: 22px;
            color: #1e2a47;
            text-align: center;
        }
        @media (max-width: 992px) {
            #sidebar { transform: translateX(-100%); z-index: 2000; }
            .navbar-custom, #content { margin-left: 0; }
        }
    </style>
</head>
<body>

<nav id="sidebar">
    <div class="sidebar-header">
        SafeCity360
        <span>Police Branch Panel</span>
    </div>
    <ul>
        <li><a href="welcomeBranch.jsp"><i class="fas fa-th-large"></i> Dashboard</a></li>
        <li class="active"><a href="addMissingPeople.jsp"><i class="fas fa-plus-circle"></i> Add Missing People</a></li>
        <li><a href="viewmissingpeople.jsp"><i class="fas fa-eye"></i> View Missing People</a></li>
        <li><a href="policeViewLocations.jsp"><i class="fas fa-map-marker-alt"></i> View Locations</a></li>
        <li><a href="viewNewsPolice.jsp"><i class="fas fa-newspaper"></i> City News</a></li>
        <li><a href="findLogBranch.jsp"><i class="fas fa-users"></i> View Logs</a></li>
        <li><a href="policeCrowdView.jsp"><i class="fas fa-chart-area"></i> Crowd Density</a></li>
        <li><a href="LogoutServlet"><i class="fas fa-sign-out-alt"></i> Logout</a></li>
    </ul>
</nav>

<div class="navbar-custom">
    <div><strong>SafeCity360</strong></div>
    <div><i class="fas fa-user-circle"></i> Branch</div>
</div>

<div id="content">
    <div class="form-card">
        <div class="page-title">Upload Supporting Document</div>
        <form action="Uploaddoc" method="post" enctype="multipart/form-data">
            <input type="hidden" name="id" value="<%= session.getAttribute("last_missing_id") != null ? session.getAttribute("last_missing_id") : "" %>">

            <div class="form-group mb-4">
                <label for="docu">Upload ID Proof (PDF, JPG, JPEG, or PNG — max 10 MB)</label>
                <input type="file" id="docu" class="form-control" name="docu" accept=".pdf,.jpg,.jpeg,.png" required>
            </div>

            <div class="text-center">
                <button type="submit" class="btn btn-primary px-4">Upload</button>
                <a href="addMissingPeople.jsp" class="btn btn-outline-secondary ms-2">Back</a>
            </div>
        </form>
    </div>
</div>

</body>
</html>
