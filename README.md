# Task To The Future

## Description
The main goal of this project is to help students see and learn the changes introduced in Java from version 8 to version 25 through hands-on examples.

To achieve this, this simple Java EE task management application was created to help users organize and prioritize their work. It provides a user-friendly interface for creating, editing, deleting, and completing tasks, as well as setting due dates and reminders.

## Project Structure
The project is structured as follows: each subfolder (such as java-08 or java-11) contains the source code for the web service written in the corresponding Java version.

## Java EE - REST WebServices

Let's start with Java 8, the fundamental principles of REST, and how applications communicate with each other over HTTP. We will then look at practical Java implementations using JAX-RS.

### What is a Web Service?
A Web Service is a software interface that allows two independent applications to communicate with each other over a network.

### What is REST?
Representational State Transfer (REST) is an **architectural style** for designing networked applications. It is a set of constraints and properties that can be used to design distributed systems. RESTful systems are designed to be scalable, maintainable, and easy to use.

### How do Web Services communicate over HTTP?
Web Services communicate with each other over the Hypertext Transfer Protocol (HTTP). HTTP is a protocol used for transmitting data over the internet. It defines a set of rules for how clients and servers should interact with each other. Web Services use HTTP methods such as GET, POST, PUT, and DELETE to perform operations on resources.

### What is JAX-RS?
Java API for RESTful Web Services (JAX-RS) is a **Java API** for developing RESTful web services. It provides a set of annotations and interfaces that can be used to create RESTful web services. JAX-RS is part of the Java EE specification and is supported by most Java EE application servers.

#### Versions since Java 8
| **JAX-RS** | **Platform** | **Year** | **Main additions** |
|----------|------------|----------|--------------------|
| JAX-RS 2.0 | Java EE 7 | 2013 | Client API, filters/interceptors, async, bean validation |
| JAX-RS 2.1 | Java EE 8 | 2017 | Server-Sent Events, reactive client (CompletionStage), JSON-B |
| JAX-RS 2.2 | Java EE 9 | 2018 | Package renamed javax.ws.rs to jakarta.ws.rs, no new features |
| JAX-RS 3.0 | Java EE 10 | 2020 | Java SE bootstrap API, multipart support, Support for HTTP/2 and WebSocket |

#### Implementations
- Jersey: the reference implementation, and the one WebLogic uses
- RESTEasy: used by WildFly/JBoss
- Apache CXF

### What it is good for and where to use it
Typical uses: 
- A backend for web frontends (like Angular, React) and mobile apps
- Communication between microservices
- Public APIs for partners or customers
- Integration between systems (ERP talking to a webshop)

Use REST when the client needs simple, stateless access to data over HTTP and JSON is enough.

### The principles REST is based on
REST comes from Roy Fielding's dissertation and rests on six constrains:
- Client-server: the client and server are separate and can evolve independently
- Stateless: every request carries everything the server needs, and the server keeps no session per client. This is what makes scaling easy.
- Cacheable: responses state whether they may be cached.
- Uniform interface: resources are identified by URLs, and you act on them through standard HTTP methods.
- Layered system: proxies, load balancers and gateways can sit in between without the client noticing.
- Code on demand (optional): the server may send executable code to the client. This is rarely used.

The central idea is that everything is a **__resource__**, named with a **__noun__**:
- >**Good:**  GET /tasks/1
- >**Bad:**  GET /getTasks?id=1

### What is a REST resource?
A resource is a logical entity that can be identified through a URI.
A resource does not necessarily corresponding to a database table or java entity. It represents something meaningful to API consumer.

#### Resource vs. representation
A Task in our application is a resource. A representation is a specific format of a resource, such as JSON or XML.

JSON:
```JSON
{
    "id": 1,
    "name": "Task 1"
}
```
or XML:
```XML
<task>
    <id>1</id>
    <name>Task 1</name>
</task>
```

### HTTP Methods
| **Method** | **Purpose** | **Example** | **Safe** | **Idempotent** |
|------------|-------------|-------------|----------|----------------|
| **GET**    | Retrieve/Read a resource | GET /tasks/1 | Yes | Yes |
| **POST**   | Create a new resource | POST /tasks | No | No |
| **PUT**    | Update an existing resource | PUT /tasks/1 | No | Yes |
| **PATCH**  | Partially update an existing resource | PATCH /tasks/1 | No | No (not guaranteed)|
| **DELETE** | Delete a resource | DELETE /tasks/1 | No | Yes |
| **HEAD**   | Retrieve metadata about a resource (like GET, but headers only) | HEAD /tasks/1 | Yes | Yes |
| **OPTIONS**| Retrieve supported HTTP methods for a resource | OPTIONS /tasks/1 | Yes | Yes |

- **Safe** means the request changes nothing on the server.
- **Idempotent** means sending the same request twice has the same effect as sending it once. This matters when a client retries after a network error: retrying a PUT is harmless, retrying a POST or DELETE are not.

