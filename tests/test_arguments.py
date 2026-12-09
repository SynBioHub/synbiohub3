import argparse, sys

# URI prefix sent in POST /setup (first_time_setup.py). Also passed to the SBOL
# validator for GFF/FASTA download equality checks, and used to build absolute
# object URIs in tests (e.g. test_edit.py). Keep this aligned with the SBH3
# instance under test (localhost:6789) so registry/WoR validation treats local
# URIs as local rather than as https://synbiohub.org.
SETUP_URI_PREFIX = "http://localhost:6789/"
# Public named graph used by setup defaultGraph and add-igem-data uploads.
SETUP_DEFAULT_GRAPH = SETUP_URI_PREFIX.rstrip("/") + "/public"

def test_print(string):
    sys.stdout.write("[synbiohub test] ")
    sys.stdout.write(string)
    sys.stdout.write("\n")


parser = argparse.ArgumentParser()

parser.add_argument("--resetalltests", help="reset all tests for requests by saving responses for future comparisons. Should only be run if working on the test suite implementation itself and all tests have passed.",
                    action = "store_true")

parser.add_argument("--sbh1serveraddress",
                    help="specify the synbiohub server to test.",
                    default = "http://localhost:7777/")

parser.add_argument("--sbh3serveraddress",
                    help="specify the synbiohub server to test.",
                    default = "http://localhost:6789/")

parser.add_argument("--resetgetrequests",
                    help = "reset a get request test by saving the result of the request for future comparison. Use this option after verifying that a request works correctly.",
                    default = [],
                    nargs = '*')

parser.add_argument("--resetpostrequests",
                    help = "reset a post request test by saving the result of the request for future comparison. Use this option after verifying that a request works correctly.",
                    default = [],
                    nargs = '*')



# the following two arguments are not used in the test_suite itself, but are used by the test.sh script
parser.add_argument("--stopaftertestsuite",
                    help = "stop after the test suite has run in order to keep the test server running. This can be used to view the state of the synbiohub instance after the tests have run but before sboltestrunner has been run.",
                    action = 'store_true')
parser.add_argument("--stopafterstart",
                    help = "do not run the test suite, just start up a new test synbiohub instance.",
                    action = "store_true")


args = parser.parse_args()

# format it with a slash if the slash is missing
if args.sbh1serveraddress[-1] != '/':
    args.sbh1serveraddress = args.sbh1serveraddress + '/'

# format it with a slash if the slash is missing
if args.sbh3serveraddress[-1] != '/':
    args.sbh3serveraddress = args.sbh3serveraddress + '/'


if args.resetalltests:
    test_print("resetting all tests by saving every request for future comparisons. You should not have run this unless you are working on the test suite implementation itself and have verified that all tests passed before the reset.")
